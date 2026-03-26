package com.startwise.repository;

import com.startwise.entity.StartupIdea;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StartupIdeaRepository extends JpaRepository<StartupIdea, Long> {
}
