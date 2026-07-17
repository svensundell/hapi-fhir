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
import jakarta.annotation.Nonnull;
import jakarta.annotation.Nullable;
import org.apache.commons.lang3.StringUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Plans terminology refresh operations after package installation or CodeSystem updates
 * in partitioned repositories.
 */
public class TerminologyRefreshPlanner {

	public static final Set<TermValueSetPreExpansionStatusEnum> INVALIDATED_STATUSES =
			Collections.unmodifiableSet(EnumSet.of(
					TermValueSetPreExpansionStatusEnum.NOT_EXPANDED,
					TermValueSetPreExpansionStatusEnum.EXPANSION_IN_PROGRESS,
					TermValueSetPreExpansionStatusEnum.FAILED_TO_EXPAND));

	private final List<RefreshAction> myPlannedActions = new ArrayList<>();

	public void planInvalidation(String theValueSetUrl, String theTriggerReason) {
		myPlannedActions.add(new RefreshAction(
				RefreshActionType.INVALIDATE, theValueSetUrl, null, theTriggerReason));
	}

	public void planReExpansion(String theValueSetUrl, @Nullable String theVersion, String theTriggerReason) {
		myPlannedActions.add(new RefreshAction(
				RefreshActionType.RE_EXPAND, theValueSetUrl, theVersion, theTriggerReason));
	}

	public void planCodeSystemCascade(String theCodeSystemUrl, int theAffectedValueSetCount) {
		myPlannedActions.add(new RefreshAction(
				RefreshActionType.CODESYSTEM_CASCADE,
				theCodeSystemUrl,
				String.valueOf(theAffectedValueSetCount),
				"CodeSystem content changed"));
	}

	@Nonnull
	public List<RefreshAction> getPlannedActions() {
		return Collections.unmodifiableList(myPlannedActions);
	}

	public boolean hasPendingReExpansions() {
		return myPlannedActions.stream().anyMatch(a -> a.myType == RefreshActionType.RE_EXPAND);
	}

	public int getActionCount() {
		return myPlannedActions.size();
	}

	public enum RefreshActionType {
		INVALIDATE,
		RE_EXPAND,
		CODESYSTEM_CASCADE
	}

	public static final class RefreshAction {
		private final RefreshActionType myType;
		private final String myPrimaryUrl;
		private final String mySecondary;
		private final String myReason;

		public RefreshAction(
				RefreshActionType theType,
				String thePrimaryUrl,
				@Nullable String theSecondary,
				String theReason) {
			myType = theType;
			myPrimaryUrl = thePrimaryUrl;
			mySecondary = theSecondary;
			myReason = theReason;
		}

		public RefreshActionType getType() {
			return myType;
		}

		public String getPrimaryUrl() {
			return myPrimaryUrl;
		}

		@Nullable
		public String getSecondary() {
			return mySecondary;
		}

		public String getReason() {
			return myReason;
		}

		@Override
		public String toString() {
			return myType + " " + myPrimaryUrl + " (" + StringUtils.abbreviate(myReason, 40) + ")";
		}
	}
}
