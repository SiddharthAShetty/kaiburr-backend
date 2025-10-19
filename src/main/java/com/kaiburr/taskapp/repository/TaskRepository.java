package com.kaiburr.taskapp.repository;

import java.util.List;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.kaiburr.taskapp.model.Task;

public interface TaskRepository extends MongoRepository<Task, String> {
    List<Task> findByNameContainingIgnoreCase(String namePart);
}