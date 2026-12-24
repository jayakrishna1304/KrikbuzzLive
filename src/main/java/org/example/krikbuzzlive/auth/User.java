package org.example.krikbuzzlive.auth;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor      // JPA needs an empty constructor
@AllArgsConstructor     // @Builder needs this one
@Builder
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)   // the table uses AUTO_INCREMENT
    private Long id;                                      // BIGINT in MySQL -> Long in Java

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, unique = true, length = 150)
    private String email;

    @Column(nullable = false)
    private String password;                              // always the BCrypt hash, never plain text

    @Enumerated(EnumType.STRING)                          // stores 'FAN' / 'ADMIN' as text
    @Column(nullable = false)
    @Builder.Default
    private Role role = Role.FAN;

    @Column(nullable = false)
    @Builder.Default
    private boolean enabled = true;                       // BOOLEAN in MySQL -> boolean in Java

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private Instant createdAt;                            // camelCase in Java, created_at in MySQL

    @UpdateTimestamp
    @Column(name = "updated_at")
    private Instant updatedAt;
}