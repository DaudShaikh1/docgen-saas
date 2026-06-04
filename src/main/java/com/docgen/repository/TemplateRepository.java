package com.docgen.repository;

import com.docgen.domain.Template;
import com.docgen.domain.Tenant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface TemplateRepository extends JpaRepository<Template, UUID> {
    Optional<Template> findByIdAndTenant(UUID id, Tenant tenant);
    List<Template> findAllByTenant(Tenant tenant);
}
