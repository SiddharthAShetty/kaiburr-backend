package com.kaiburr.taskapp.service;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.Date;
import java.util.List;

import org.springframework.stereotype.Service;

import com.kaiburr.taskapp.model.Task;
import com.kaiburr.taskapp.model.TaskExecution;
import com.kaiburr.taskapp.repository.TaskRepository;

import io.fabric8.kubernetes.api.model.Pod;
import io.fabric8.kubernetes.api.model.PodBuilder;
import io.fabric8.kubernetes.client.KubernetesClient;
import io.fabric8.kubernetes.client.KubernetesClientBuilder;

@Service
public class TaskService {

    private final TaskRepository repo;

    public TaskService(TaskRepository repo) {
        this.repo = repo;
    }

    public List<Task> findAll() {
        return repo.findAll();
    }

    public Task findById(String id) {
        return repo.findById(id).orElse(null);
    }

    public Task save(Task t) {
        validateCommand(t.getCommand());
        return repo.save(t);
    }

    public void delete(String id) {
        repo.deleteById(id);
    }

    public List<Task> searchByName(String q) {
        return repo.findByNameContainingIgnoreCase(q);
    }

    private void validateCommand(String cmd) {
        if (cmd == null)
            throw new IllegalArgumentException("Command is null");

        String[] banned = {"rm -rf", "shutdown", "reboot", "mkfs", ":>", "curl ", "wget ", "nc ", "ncat ", "sudo"};
        String lc = cmd.toLowerCase();

        for (String b : banned) {
            if (lc.contains(b))
                throw new IllegalArgumentException("Unsafe command detected: " + b);
        }

        if (cmd.trim().isEmpty())
            throw new IllegalArgumentException("Empty command");
    }

    public TaskExecution executeLocally(String command) throws Exception {
        TaskExecution te = new TaskExecution();
        te.setStartTime(new Date());

        ProcessBuilder pb = new ProcessBuilder("bash", "-c", command);
        pb.redirectErrorStream(true);
        Process p = pb.start();

        StringBuilder out = new StringBuilder();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()))) {
            String line;
            while ((line = br.readLine()) != null)
                out.append(line).append("\n");
        }

        p.waitFor();
        te.setEndTime(new Date());
        te.setOutput(out.toString());
        return te;
    }

    public TaskExecution executeInK8s(String command, String namespace) {
        TaskExecution te = new TaskExecution();
        te.setStartTime(new Date());

        try (KubernetesClient client = new KubernetesClientBuilder().build()) {
            String podName = "task-runner-" + System.currentTimeMillis();

            Pod pod = new PodBuilder()
                    .withNewMetadata().withName(podName).endMetadata()
                    .withNewSpec()
                    .withRestartPolicy("Never")
                    .addNewContainer()
                    .withName("runner")
                    .withImage("busybox:1.36.1")
                    .withCommand("sh", "-c", command + " ; sleep 1")
                    .endContainer()
                    .endSpec()
                    .build();

            client.pods().inNamespace(namespace).resource(pod).create();

            int attempts = 0;
            String logs = "";
            while (attempts < 60) {
                Thread.sleep(1000);
                Pod current = client.pods().inNamespace(namespace).withName(podName).get();

                if (current == null) {
                    attempts++;
                    continue;
                }

                String phase = current.getStatus().getPhase();
                if ("Succeeded".equals(phase) || "Failed".equals(phase)) {
                    logs = client.pods().inNamespace(namespace).withName(podName).getLog();
                    break;
                }

                attempts++;
            }

            te.setEndTime(new Date());
            te.setOutput(logs);
            client.pods().inNamespace(namespace).withName(podName).delete();

        } catch (Exception e) {
            te.setEndTime(new Date());
            te.setOutput("Error: " + e.getMessage());
        }

        return te;
    }
}
