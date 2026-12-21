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

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import io.micrometer.core.instrument.Metrics;

/**
 * Handles cancellation of upcoming visits.
 */
@Controller
class VisitCancelController {

	private final OwnerRepository owners;

	VisitCancelController(OwnerRepository owners) {
		this.owners = owners;
	}

	@PostMapping("/owners/{ownerId}/pets/{petId}/visits/{visitId}/cancel")
	public String cancelVisit(@PathVariable int ownerId, @PathVariable int petId, @PathVariable int visitId,
			RedirectAttributes redirectAttributes) {
		Owner owner = this.owners.findById(ownerId)
			.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Owner not found"));
		Pet pet = owner.getPet(petId);
		if (pet == null) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Pet not found");
		}
		Visit visit = pet.getVisits()
			.stream()
			.filter(v -> v.getId() != null && v.getId() == visitId)
			.findFirst()
			.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Visit not found"));
		if (!visit.isUpcoming()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only upcoming visits can be cancelled");
		}
		pet.removeVisit(visit);
		this.owners.save(owner);
		Metrics.counter("petclinic.visit.cancelled").increment();
		redirectAttributes.addFlashAttribute("message", "Visit cancelled");
		return "redirect:/owners/{ownerId}";
	}

}
