package com.washukorean.community.forum;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ForumBoardRepository extends JpaRepository<ForumBoard, Long> {
    List<ForumBoard> findByStatusOrderByDisplayOrderAscIdAsc(ForumBoard.Status status);
}
