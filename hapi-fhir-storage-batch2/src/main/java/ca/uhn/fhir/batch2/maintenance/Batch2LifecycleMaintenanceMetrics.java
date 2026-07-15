/*-
 * #%L
 * HAPI FHIR JPA Server - Batch2 Task Processor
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
package ca.uhn.fhir.batch2.maintenance;

import ca.uhn.fhir.batch2.model.JobInstance;
import ca.uhn.fhir.batch2.model.WorkChunkStatusEnum;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.EnumMap;
import java.util.Map;
import java.util.Set;

/**
 * Collects lightweight metrics during Batch2 maintenance passes for lifecycle-related
 * jobs such as package installation and terminology pre-expansion.
 */
public class Batch2LifecycleMaintenanceMetrics {

	private static final Logger ourLog = LoggerFactory.getLogger(Batch2LifecycleMaintenanceMetrics.class);

	private static final Batch2LifecycleMaintenanceMetrics ourInstance = new Batch2LifecycleMaintenanceMetrics();

	private final Map<WorkChunkStatusEnum, Long> myLastPassChunkCounts = new EnumMap<>(WorkChunkStatusEnum.class);

	public static Batch2LifecycleMaintenanceMetrics getInstance() {
		return ourInstance;
	}

	public void recordChunkStatusDistribution(String theJobDefinitionId, Set<WorkChunkStatusEnum> theStatuses) {
		if (theJobDefinitionId == null || theStatuses == null) {
			return;
		}
		for (WorkChunkStatusEnum status : WorkChunkStatusEnum.values()) {
			long count = theStatuses.contains(status) ? 1L : 0L;
			myLastPassChunkCounts.merge(status, count, Long::sum);
		}
		ourLog.trace(
				"Batch2 lifecycle metrics for {}: observed statuses {}",
				theJobDefinitionId,
				theStatuses);
	}

	public void recordGatedAdvancementDecision(JobInstance theInstance, boolean theCanAdvance) {
		if (theInstance == null) {
			return;
		}
		ourLog.debug(
				"Gated job {} step {} advancement decision: {}",
				theInstance.getInstanceId(),
				theInstance.getCurrentGatedStepId(),
				theCanAdvance ? "advance" : "hold");
	}

	public Map<WorkChunkStatusEnum, Long> getLastPassChunkCounts() {
		return Map.copyOf(myLastPassChunkCounts);
	}

	public void reset() {
		myLastPassChunkCounts.clear();
	}
}
