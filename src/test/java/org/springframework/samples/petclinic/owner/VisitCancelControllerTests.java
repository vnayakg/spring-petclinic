/*
 * Copyright 2012-2025 the original author or authors.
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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledInNativeImage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.aot.DisabledInAotMode;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import io.micrometer.core.instrument.Metrics;

/**
 * Test class for {@link VisitCancelController}
 */
@WebMvcTest(VisitCancelController.class)
@DisabledInNativeImage
@DisabledInAotMode
class VisitCancelControllerTests {

	private static final int OWNER_ID = 1;

	private static final int PET_ID = 1;

	private static final int FUTURE_VISIT_ID = 10;

	private static final int PAST_VISIT_ID = 11;

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private OwnerRepository owners;

	private Pet pet;

	private Visit future;

	@BeforeEach
	void init() {
		Owner owner = new Owner();
		pet = new Pet();
		pet.setId(PET_ID);
		owner.addPet(pet);
		future = visit(FUTURE_VISIT_ID, LocalDate.now().plusDays(3));
		pet.addVisit(future);
		pet.addVisit(visit(PAST_VISIT_ID, LocalDate.now().minusDays(3)));
		given(this.owners.findById(OWNER_ID)).willReturn(Optional.of(owner));
	}

	private static Visit visit(int id, LocalDate date) {
		Visit v = new Visit();
		v.setId(id);
		v.setDate(date);
		v.setDescription("checkup");
		return v;
	}

	@Test
	void cancelFutureVisit() throws Exception {
		double before = Metrics.counter("petclinic.visit.cancelled").count();
		mockMvc.perform(post("/owners/{o}/pets/{p}/visits/{v}/cancel", OWNER_ID, PET_ID, FUTURE_VISIT_ID))
			.andExpect(status().is3xxRedirection())
			.andExpect(flash().attribute("message", "Visit cancelled"));
		assertThat(pet.getVisits()).hasSize(1).doesNotContain(future);
		verify(owners).save(any(Owner.class));
		assertThat(Metrics.counter("petclinic.visit.cancelled").count()).isEqualTo(before + 1);
	}

	@Test
	void cancelPastVisitRejected() throws Exception {
		mockMvc.perform(post("/owners/{o}/pets/{p}/visits/{v}/cancel", OWNER_ID, PET_ID, PAST_VISIT_ID))
			.andExpect(status().isBadRequest());
		assertThat(pet.getVisits()).hasSize(2);
		verify(owners, never()).save(any(Owner.class));
	}

	@Test
	void cancelUnknownVisitRejected() throws Exception {
		mockMvc.perform(post("/owners/{o}/pets/{p}/visits/{v}/cancel", OWNER_ID, PET_ID, 999))
			.andExpect(status().isNotFound());
		verify(owners, never()).save(any(Owner.class));
	}

	@Test
	void cancelWithWrongPetRejected() throws Exception {
		mockMvc.perform(post("/owners/{o}/pets/{p}/visits/{v}/cancel", OWNER_ID, 99, FUTURE_VISIT_ID))
			.andExpect(status().isNotFound());
		verify(owners, never()).save(any(Owner.class));
	}

	@Test
	void cancelWithGetNotAllowed() throws Exception {
		mockMvc.perform(get("/owners/{o}/pets/{p}/visits/{v}/cancel", OWNER_ID, PET_ID, FUTURE_VISIT_ID))
			.andExpect(status().isMethodNotAllowed());
	}

}
