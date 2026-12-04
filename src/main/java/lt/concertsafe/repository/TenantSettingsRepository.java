package lt.concertsafe.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import lt.concertsafe.domain.TenantSettings;

public interface TenantSettingsRepository extends JpaRepository<TenantSettings, String> {
}
