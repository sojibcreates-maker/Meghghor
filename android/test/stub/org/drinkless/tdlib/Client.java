package org.drinkless.tdlib;
public final class Client {
    public interface ResultHandler { void onResult(TdApi.Object object); }
    public interface ExceptionHandler { void onException(Throwable e); }
    public interface LogMessageHandler { void onLogMessage(int verbosityLevel, String message); }
    ResultHandler h;
    public static Client create(ResultHandler updateHandler, ExceptionHandler a, ExceptionHandler b) {
        Client c = new Client(); c.h = updateHandler;
        new Thread(() -> { try { Thread.sleep(50); } catch (Exception e) {} updateHandler.onResult(new TdApi.UpdateAuthorizationState(new TdApi.AuthorizationStateReady())); }).start();
        return c;
    }
    public void send(TdApi.Function q, ResultHandler r) { if (r != null) new Thread(() -> r.onResult(new TdApi.Error(400, "stub"))).start(); }
    public void send(TdApi.Function q, ResultHandler r, ExceptionHandler e) { send(q, r); }
    public static TdApi.Object execute(TdApi.Function q) { return null; }
    public static void setLogMessageHandler(int l, LogMessageHandler h) {}
}
