package com.serveos.account;

import java.util.Set;

// Each role gets only what the job needs (least privilege).
public enum Role {

	OWNER(Set.of(Permission.values())),
	MANAGER(Set.of(Permission.ADD_TODAYS_SALES, Permission.MANAGE_SALES, Permission.MANAGE_EXPENSES)),
	STAFF(Set.of(Permission.ADD_TODAYS_SALES));

	private final Set<Permission> permissions;

	Role(Set<Permission> permissions) {
		this.permissions = permissions;
	}

	public boolean can(Permission permission) {
		return permissions.contains(permission);
	}

}
