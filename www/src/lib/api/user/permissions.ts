export const ServerPermission = {
  VIEW_SERVER: "VIEW_SERVER",
  VIEW_METRICS: "VIEW_METRICS",
  LIST_MEMBERS: "LIST_MEMBERS",
  LIST_INVITES: "LIST_INVITES",
  INVITE_MEMBERS: "INVITE_MEMBERS",
  REMOVE_MEMBERS: "REMOVE_MEMBERS",
  REVOKE_INVITES: "REVOKE_INVITES",
  LEAVE_SERVER: "LEAVE_SERVER",
  RENAME_SERVER: "RENAME_SERVER",
  DELETE_SERVER: "DELETE_SERVER",
  ROTATE_INGEST_TOKEN: "ROTATE_INGEST_TOKEN",
  ASSIGN_FOLDER: "ASSIGN_FOLDER",
} as const

export type ServerPermissionName =
  (typeof ServerPermission)[keyof typeof ServerPermission]

export function hasPermission(
  permissions: readonly ServerPermissionName[],
  permission: ServerPermissionName
): boolean {
  return permissions.includes(permission)
}
