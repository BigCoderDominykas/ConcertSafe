package lt.concertsafe.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** A person who can log in. Belongs to one tenant and has one role. */
@Entity
@Table(name = "users")
public class User {

	@Id
	private String username;

	private String tenantId;

	private String passwordHash;

	@Enumerated(EnumType.STRING)
	private Role role;

	protected User() {
		// required by JPA
	}

	public String getUsername() {
		return username;
	}

	public String getTenantId() {
		return tenantId;
	}

	public String getPasswordHash() {
		return passwordHash;
	}

	public Role getRole() {
		return role;
	}

}
