package com.libteca.repository;

import com.libteca.entity.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
    // Serializa novos empréstimos da mesma conta, inclusive em exemplares diferentes.
    @org.springframework.data.jpa.repository.Modifying(flushAutomatically = true)
    @org.springframework.data.jpa.repository.Query("update Usuario u set u.nome = u.nome where u.id = :id")
    int bloquearEmprestimos(@org.springframework.data.repository.query.Param("id") Long id);
    boolean existsByRoleIn(java.util.List<com.libteca.enums.Role> roles);

    Optional<Usuario> findByEmail(String email);

    //Verificação não contando com o própio ID
    boolean existsByEmailAndIdNot(String email, Long id);

    boolean existsByEmail(String email);
}

