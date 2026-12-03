package com.staysphere.entity;

import com.staysphere.enums.Role;
import jakarta.persistence.*;
import lombok.*;

/** Role lookup row (table ROLES). */
@Entity
@Table(name = "roles")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RoleEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "role_seq")
    @SequenceGenerator(name = "role_seq", sequenceName = "seq_roles", allocationSize = 1)
    @Column(name = "role_id")
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "role_name", nullable = false, unique = true, length = 30)
    private Role roleName;

    @Column(length = 200)
    private String description;
}
