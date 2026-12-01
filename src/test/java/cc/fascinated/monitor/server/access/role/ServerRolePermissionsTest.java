package cc.fascinated.monitor.server.access.role;

import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Spells out what each role may do, so granting a role something new (or taking something away) is a visible,
 * deliberate edit to this table rather than a silent change in the enum.
 */
class ServerRolePermissionsTest {
	private static final Set<ServerPermission> OWNER_PERMISSIONS = EnumSet.of(
			ServerPermission.VIEW_SERVER,
			ServerPermission.VIEW_METRICS,
			ServerPermission.LIST_MEMBERS,
			ServerPermission.LIST_INVITES,
			ServerPermission.INVITE_MEMBERS,
			ServerPermission.REMOVE_MEMBERS,
			ServerPermission.REVOKE_INVITES,
			ServerPermission.RENAME_SERVER,
			ServerPermission.DELETE_SERVER,
			ServerPermission.ROTATE_INGEST_TOKEN,
			ServerPermission.ASSIGN_FOLDER);

	private static final Set<ServerPermission> VIEWER_PERMISSIONS = EnumSet.of(
			ServerPermission.VIEW_SERVER,
			ServerPermission.VIEW_METRICS,
			ServerPermission.LEAVE_SERVER,
			ServerPermission.ASSIGN_FOLDER);

	@Test
	void ownerHoldsExactlyTheManagementPermissionsAndCannotLeave() {
		assertThat(ServerRole.OWNER.permissions()).containsExactlyInAnyOrderElementsOf(OWNER_PERMISSIONS);
		assertThat(ServerRole.OWNER.has(ServerPermission.LEAVE_SERVER)).isFalse();
	}

	@Test
	void viewerHoldsExactlyTheReadOnlyPermissions() {
		assertThat(ServerRole.VIEWER.permissions()).containsExactlyInAnyOrderElementsOf(VIEWER_PERMISSIONS);
	}

	@Test
	void onlyTheViewerCanBeRemoved() {
		assertThat(ServerRole.OWNER.isRemovable()).isFalse();
		assertThat(ServerRole.VIEWER.isRemovable()).isTrue();
	}

	@Test
	void everyPermissionIsGrantedToSomeRoleAndEveryRoleIsInThisTable() {
		assertThat(ServerRole.values()).containsExactlyInAnyOrder(ServerRole.OWNER, ServerRole.VIEWER);
		for (ServerPermission permission : ServerPermission.values()) {
			assertThat(ServerRole.OWNER.has(permission) || ServerRole.VIEWER.has(permission))
					.as("%s is granted to nobody", permission).isTrue();
		}
	}
}
