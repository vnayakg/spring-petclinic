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

	@Autowired
	private org.springframework.cache.CacheManager cacheManager;

	@Test
	void specialtyFilterQueriesAreNotCached() {
		org.springframework.data.domain.Pageable p = org.springframework.data.domain.PageRequest.of(0, 5);
		String unknown = "no-such-specialty";
		vets.findDistinctBySpecialtiesName(unknown, p);
		vets.findDistinctBySpecialtiesName("surgery", p);
		org.springframework.cache.Cache cache = cacheManager.getCache("vets");
		assertThat(cache).isNotNull();
		assertThat(cache.get(unknown)).isNull();
		assertThat(cache.get("surgery")).isNull();
		assertThat(cache.get(org.springframework.cache.interceptor.SimpleKey.EMPTY)).isNull();
		assertThat(
				((org.springframework.cache.caffeine.CaffeineCache) cache).getNativeCache().asMap().keySet().toString())
			.doesNotContain(unknown);
	}

}
