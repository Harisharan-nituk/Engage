package com.engage.organization.service;

import com.engage.organization.document.RoleDefinitionDocument;
import com.engage.organization.repository.RoleDefinitionRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.LinkedHashSet;
import java.util.Set;

@Component
public class RolePermissionBackfill implements ApplicationRunner {

    private final RoleDefinitionRepository roleDefinitionRepository;

    public RolePermissionBackfill(RoleDefinitionRepository roleDefinitionRepository) {
        this.roleDefinitionRepository = roleDefinitionRepository;
    }

    @Override
    public void run(ApplicationArguments args) {
        for (RoleDefinitionDocument definition : roleDefinitionRepository.findAll()) {
            Set<String> permissions = definition.getPermissions() == null
                    ? new LinkedHashSet<>()
                    : new LinkedHashSet<>(definition.getPermissions());
            boolean changed = false;
            for (String permission : RolePermissionCatalog.defaultsFor(definition.getRole())) {
                changed |= permissions.add(permission);
            }
            if (changed) {
                definition.setPermissions(permissions);
                roleDefinitionRepository.save(definition);
            }
        }
    }
}
