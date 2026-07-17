/*-
 * #%L
 * HAPI FHIR JPA Server
 * %%
 * Copyright (C) 2014 - 2026 Smile CDR, Inc.
 * %%
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 * #L%
 */
package ca.uhn.fhir.jpa.partition.lifecycle;

import ca.uhn.fhir.jpa.entity.TermValueSetPreExpansionStatusEnum;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TerminologyRefreshPlannerTest {

	@Test
	void plannerAccumulatesMultipleActions() {
		TerminologyRefreshPlanner planner = new TerminologyRefreshPlanner();
		planner.planInvalidation("http://example.org/ValueSet/a", "package install");
		planner.planReExpansion("http://example.org/ValueSet/a", "1.0", "manual refresh");

		assertThat(planner.getActionCount()).isEqualTo(2);
		assertThat(planner.hasPendingReExpansions()).isTrue();
	}

	@Test
	void invalidatedStatusesIncludeInProgressAndFailed() {
		assertThat(TerminologyRefreshPlanner.INVALIDATED_STATUSES)
				.contains(
						TermValueSetPreExpansionStatusEnum.NOT_EXPANDED,
						TermValueSetPreExpansionStatusEnum.EXPANSION_IN_PROGRESS,
						TermValueSetPreExpansionStatusEnum.FAILED_TO_EXPAND);
	}
}
