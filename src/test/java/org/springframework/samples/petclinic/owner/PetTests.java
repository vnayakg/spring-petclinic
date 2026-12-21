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

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

class PetTests {

	private static final LocalDate TODAY = LocalDate.of(2026, 6, 15);

	private Pet petBornOn(LocalDate birthDate) {
		Pet pet = new Pet();
		pet.setBirthDate(birthDate);
		return pet;
	}

	@Test
	void bornTodayIsZeroMonths() {
		assertThat(petBornOn(TODAY).getAge(TODAY)).isEqualTo(new Pet.Age(0, false));
	}

	@Test
	void underOneYearIsInMonths() {
		assertThat(petBornOn(TODAY.minusMonths(5)).getAge(TODAY)).isEqualTo(new Pet.Age(5, false));
		assertThat(petBornOn(TODAY.minusYears(1).plusDays(1)).getAge(TODAY)).isEqualTo(new Pet.Age(11, false));
	}

	@Test
	void oneYearOrMoreIsInYears() {
		assertThat(petBornOn(TODAY.minusYears(1)).getAge(TODAY)).isEqualTo(new Pet.Age(1, true));
		assertThat(petBornOn(TODAY.minusYears(3).minusMonths(4)).getAge(TODAY)).isEqualTo(new Pet.Age(3, true));
	}

	@Test
	void unknownOrFutureBirthDateHasNoAge() {
		assertThat(petBornOn(null).getAge(TODAY)).isNull();
		assertThat(petBornOn(TODAY.plusDays(1)).getAge(TODAY)).isNull();
	}

}
