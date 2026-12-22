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

import java.time.LocalDate;
import java.util.Objects;

import io.micrometer.core.instrument.Metrics;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Cancels upcoming visits. Kept apart from {@link VisitController}, whose model attribute
 * adds a new visit to the pet on every request, which would be saved with the owner.
 */
@Controller
class VisitCancellationController {

	private final OwnerRepository owners;

	public VisitCancellationController(OwnerRepository owners) {
		this.owners = owners;
	}

	@PostMapping("/owners/{ownerId}/pets/{petId}/visits/{visitId}/cancel")
	public String cancelVisit(@PathVariable("ownerId") int ownerId, @PathVariable("petId") int petId,
			@PathVariable("visitId") int visitId, RedirectAttributes redirectAttributes) {
		Owner owner = this.owners.findById(ownerId).orElseThrow(() -> notFound("Owner", ownerId));
		Pet pet = owner.getPet(petId);
		if (pet == null) {
			throw notFound("Pet", petId);
		}
		Visit visit = pet.getVisits()
			.stream()
			.filter(candidate -> Objects.equals(candidate.getId(), visitId))
			.findFirst()
			.orElseThrow(() -> notFound("Visit", visitId));
		if (visit.getDate() == null || !visit.getDate().isAfter(LocalDate.now())) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only future visits can be cancelled");
		}

		pet.getVisits().remove(visit);
		this.owners.save(owner);
		Metrics.counter("petclinic.visit.cancelled").increment();
		redirectAttributes.addFlashAttribute("message", "Visit cancelled");
		return "redirect:/owners/{ownerId}";
	}

	private static ResponseStatusException notFound(String type, int id) {
		return new ResponseStatusException(HttpStatus.NOT_FOUND, type + " not found with id: " + id);
	}

}
