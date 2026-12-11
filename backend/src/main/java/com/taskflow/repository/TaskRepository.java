package com.taskflow.repository;

import com.taskflow.entity.Task;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;


public interface TaskRepository extends MongoRepository<Task, String> {

    List<Task> findByBoardId(String boardId);
    List<Task> findByBoardIdOrderByPositionAsc(String boardId);
    List<Task> findByListIdOrderByPositionAsc(String listId);
    List<Task> findByAssigneeIdsContaining(String userId);
}
