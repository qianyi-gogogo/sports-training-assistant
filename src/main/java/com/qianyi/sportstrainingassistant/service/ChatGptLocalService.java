package com.qianyi.sportstrainingassistant.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;

@Service
public class ChatGptLocalService {
    private final ObjectMapper mapper;
    private final boolean enabled;
    private final Path script = Path.of("integrations/chatgpt-local/bridge.mjs").toAbsolutePath();
    private final Set<Long> busy = ConcurrentHashMap.newKeySet();
    public ChatGptLocalService(ObjectMapper mapper,
            @Value("${app.ai.chatgpt-local.enabled:false}") boolean enabled,
            @Value("${server.address:}") String address) {
        this.mapper=mapper;
        this.enabled=enabled && "127.0.0.1".equals(address)
                && System.getProperty("os.name","").startsWith("Windows");
    }
    public boolean installed() {
        return enabled && Files.isRegularFile(script) && Files.isRegularFile(
                script.getParent().resolve("devkit/packages/local/dist/index.js"));
    }
    public record Status(boolean available, boolean connected, boolean sharing) {}
    public Status status(Long userId) {
        if (!installed()) return new Status(false,false,false);
        try { return state(run(userId,"status",Map.of())); }
        catch (ResponseStatusException e) { return new Status(true,false,false); }
    }
    public Status connect(Long userId) { return state(run(userId,"connect",Map.of())); }
    public Status disconnect(Long userId) { return state(run(userId,"disconnect",Map.of())); }
    private Status state(JsonNode node) {
        return new Status(true,node.path("connected").asBoolean(),node.path("sharing").asBoolean());
    }
    public String infer(Long userId,String model,String instructions,String input) {
        return run(userId,"infer",Map.of("model",model,"instructions",instructions,"input",input))
                .path("text").asString("");
    }
    private JsonNode run(Long userId,String action,Map<String,Object> fields) {
        if (!installed()) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"请先安装并启用本地 ChatGPT 连接");
        if (!busy.add(userId)) throw new ResponseStatusException(HttpStatus.CONFLICT,"ChatGPT 操作正在进行，请稍候");
        Process process=null;
        try {
            var payload=new HashMap<String,Object>(fields);
            payload.put("userId",userId.toString()); payload.put("action",action);
            var builder=new ProcessBuilder("node",script.toString()).redirectError(ProcessBuilder.Redirect.DISCARD);
            builder.environment().keySet().removeIf(k ->
                    k.equalsIgnoreCase("DB_PASSWORD") || k.toUpperCase(Locale.ROOT).startsWith("OPENAI_"));
            process=builder.start();
            final Process running=process;
            var reader=CompletableFuture.supplyAsync(()->{
                try(var stream=running.getInputStream()) {
                    byte[] bytes=stream.readNBytes(20*1024*1024+1);
                    if(bytes.length>20*1024*1024) throw new IllegalStateException("Oversized response");
                    return new String(bytes,StandardCharsets.UTF_8);
                } catch(Exception e) { throw new CompletionException(e); }
            });
            try(var stream=process.getOutputStream()) {
                stream.write(mapper.writeValueAsString(payload).getBytes(StandardCharsets.UTF_8));
            }
            if(!process.waitFor("status".equals(action)?20:230,TimeUnit.SECONDS))
                throw new ResponseStatusException(HttpStatus.GATEWAY_TIMEOUT,"ChatGPT 操作超时，请重试");
            if(process.exitValue()!=0) throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,"本地 ChatGPT SDK 启动失败");
            JsonNode result=mapper.readTree(reader.get(5,TimeUnit.SECONDS).strip());
            if(!result.path("ok").asBoolean()) {
                String code=result.path("error").asString("local_connection_failed");
                if(!code.matches("[a-z0-9_]{1,80}")) code="local_connection_failed";
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,"ChatGPT 连接或请求失败："+code);
            }
            return result;
        } catch(ResponseStatusException e) { throw e; }
        catch(InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"ChatGPT 操作中断");
        } catch(Exception e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,"本地 ChatGPT 连接失败，请检查 Node.js 和安装步骤");
        } finally {
            if(process!=null&&process.isAlive()) process.destroyForcibly();
            busy.remove(userId);
        }
    }
}
