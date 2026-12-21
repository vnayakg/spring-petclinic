package org.springframework.samples.petclinic.vet;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Collection;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Verifies cached repository methods do not collide in the shared "vets" cache.
 */
@SpringBootTest
class VetRepositoryCacheTests {

	@Autowired
	private VetRepository vets;

	@Test
	void specialtyNamesAndFindAllDoNotCollide() {
		List<String> names = vets.findAllSpecialtyNames();
		Collection<Vet> all = vets.findAll();
		assertThat(vets.findAllSpecialtyNames()).isEqualTo(names);
		assertThat(vets.findAll()).hasSameSizeAs(all);
		assertThat(all).allSatisfy(v -> assertThat(v).isInstanceOf(Vet.class));
		assertThat(names).contains("surgery");
	}

}
