/*
 * Copyright 2012-2026 the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.springframework.samples.petclinic.owner;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.Optional;

import io.micrometer.core.instrument.Metrics;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledInNativeImage;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.aot.DisabledInAotMode;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Test class for {@link VisitCancellationController}
 */
@WebMvcTest(VisitCancellationController.class)
@DisabledInNativeImage
@DisabledInAotMode
class VisitCancellationControllerTests {

	private static final String CANCEL_URL = "/owners/{ownerId}/pets/{petId}/visits/{visitId}/cancel";

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private OwnerRepository owners;

	private final SimpleMeterRegistry registry = new SimpleMeterRegistry();

	private Pet pet;

	@BeforeEach
	void init() {
		Metrics.addRegistry(this.registry);
		Owner owner = new Owner();
		this.pet = new Pet();
		owner.addPet(this.pet);
		this.pet.setId(1);
		addVisit(1, LocalDate.now().plusDays(1));
		addVisit(2, LocalDate.now());
		addVisit(3, LocalDate.now().minusDays(1));
		given(this.owners.findById(1)).willReturn(Optional.of(owner));
	}

	@AfterEach
	void removeRegistry() {
		Metrics.removeRegistry(this.registry);
	}

	private void addVisit(int id, LocalDate date) {
		Visit visit = new Visit();
		visit.setId(id);
		visit.setDate(date);
		this.pet.addVisit(visit);
	}

	private double cancelledCount() {
		return Metrics.counter("petclinic.visit.cancelled").count();
	}

	@Test
	void cancelFutureVisit() throws Exception {
		double before = cancelledCount();

		this.mockMvc.perform(post(CANCEL_URL, 1, 1, 1))
			.andExpect(redirectedUrl("/owners/1"))
			.andExpect(flash().attribute("message", "Visit cancelled"));

		assertThat(this.pet.getVisits()).extracting(Visit::getId).containsExactly(2, 3);
		verify(this.owners).save(any(Owner.class));
		assertThat(cancelledCount()).isEqualTo(before + 1);
	}

	@ParameterizedTest
	@CsvSource({ "1, 1, 2, 400", "1, 1, 3, 400", "1, 1, 99, 404", "1, 99, 1, 404", "99, 1, 1, 404" })
	void rejectsCancellation(int ownerId, int petId, int visitId, int expectedStatus) throws Exception {
		double before = cancelledCount();

		this.mockMvc.perform(post(CANCEL_URL, ownerId, petId, visitId)).andExpect(status().is(expectedStatus));

		assertThat(this.pet.getVisits()).hasSize(3);
		verify(this.owners, never()).save(any(Owner.class));
		assertThat(cancelledCount()).isEqualTo(before);
	}

	@Test
	void cancelIsNotAvailableAsGet() throws Exception {
		this.mockMvc.perform(get(CANCEL_URL, 1, 1, 1)).andExpect(status().isMethodNotAllowed());
		verify(this.owners, never()).save(any(Owner.class));
	}

}
