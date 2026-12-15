package com.chess.repository;

import com.chess.dto.PlayerRankingDTO;
import com.chess.model.User;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByUsername(String username);
    boolean existsByUsername(String username);
    boolean existsByEmail(String email);

    @Query("SELECT new com.chess.dto.PlayerRankingDTO(u.username, u.elo) " +
           "FROM User u ORDER BY u.elo DESC")
    List<PlayerRankingDTO> findTopPlayers();
}
