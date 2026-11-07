package lt.concertsafe.api;

/** Every request says which tenant (organizer) it acts for in this HTTP header. */
public final class TenantHeader {

	public static final String NAME = "X-Tenant-Id";

	private TenantHeader() {
	}

}
