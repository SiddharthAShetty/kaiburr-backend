package com.kaiburr.taskapp.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.kaiburr.taskapp.model.Task;
import com.kaiburr.taskapp.model.TaskExecution;
import com.kaiburr.taskapp.service.TaskService;

@RestController
@RequestMapping("/tasks")
public class TaskController {

    private final TaskService service;

    public TaskController(TaskService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<List<Task>> all() {
        return ResponseEntity.ok(service.findAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> get(@PathVariable String id) {
        Task t = service.findById(id);
        if (t == null)
            return ResponseEntity.status(404).body("Task not found");
        return ResponseEntity.ok(t);
    }

    @PutMapping
    public ResponseEntity<?> put(@RequestBody Task task) {
        try {
            Task saved = service.save(task);
            return ResponseEntity.ok(saved);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(@PathVariable String id) {
        service.delete(id);
        return ResponseEntity.ok("Deleted");
    }

    @GetMapping("/search")
    public ResponseEntity<?> search(@RequestParam String name) {
        var res = service.searchByName(name);
        if (res.isEmpty())
            return ResponseEntity.status(404).body("No tasks found");
        return ResponseEntity.ok(res);
    }

    @PutMapping("/{id}/execute")
    public ResponseEntity<?> execute(@PathVariable String id,
                                     @RequestParam(required = false) String namespace) {
        Task t = service.findById(id);
        if (t == null)
            return ResponseEntity.status(404).body("Task not found");

        try {
            TaskExecution te;
            String runMode = System.getenv().getOrDefault("RUN_MODE", "k8s");

            if ("local".equalsIgnoreCase(runMode)) {
                te = service.executeLocally(t.getCommand());
            } else {
                if (namespace == null)
                    namespace = System.getenv().getOrDefault("KUBE_NAMESPACE", "default");
                te = service.executeInK8s(t.getCommand(), namespace);
            }

            t.getTaskExecutions().add(te);
            service.save(t);

            return ResponseEntity.ok(te);
        } catch (Exception e) {
            return ResponseEntity.status(500).body(e.getMessage());
        }
    }
}
