package com.sojib.meghghor;

import android.content.Context;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import org.drinkless.tdlib.Client;
import org.drinkless.tdlib.TdApi;
import java.io.File;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/** One TDLib client for the whole app: login, the storage channel, uploads, downloads. */
public class Tg {
    public interface Cb { void on(TdApi.Object o); }
    public interface AuthL { void on(TdApi.AuthorizationState s); }
    public interface FileL { void on(TdApi.File f); }

    static Tg inst;
    public static synchronized Tg get(Context c) { if (inst == null) inst = new Tg(c.getApplicationContext()); return inst; }

    final Context ctx; final Handler main = new Handler(Looper.getMainLooper());
    Client client;
    public volatile TdApi.AuthorizationState auth;
    public volatile TdApi.User me;
    final CopyOnWriteArrayList<AuthL> authLs = new CopyOnWriteArrayList<>();
    final ConcurrentHashMap<Integer, FileL> fileLs = new ConcurrentHashMap<>();
    final ConcurrentHashMap<Long, Cb> sendWait = new ConcurrentHashMap<>();
    final ConcurrentHashMap<Long, TdApi.Object> sendEarly = new ConcurrentHashMap<>(); // results that arrived before anyone waited
    volatile boolean paramsSent;

    Tg(Context c) {
        ctx = c;
        try { Client.execute(new TdApi.SetLogVerbosityLevel(1)); } catch (Throwable ignored) {}
        start();
    }

    void start() {
        paramsSent = false;
        client = Client.create(this::onUpdate, e -> {}, e -> {});
    }

    public boolean ready() { return auth instanceof TdApi.AuthorizationStateReady; }

    public void send(TdApi.Function f, Cb cb) { client.send(f, r -> { if (cb != null) cb.on(r); }); }
    public void sendUi(TdApi.Function f, Cb cb) { client.send(f, r -> main.post(() -> { if (cb != null) cb.on(r); })); }

    /** Blocking call for worker threads. */
    public TdApi.Object call(TdApi.Function f, long timeoutSec) {
        final TdApi.Object[] box = new TdApi.Object[1];
        CountDownLatch l = new CountDownLatch(1);
        client.send(f, r -> { box[0] = r; l.countDown(); });
        try { l.await(timeoutSec, TimeUnit.SECONDS); } catch (InterruptedException ignored) {}
        return box[0] == null ? new TdApi.Error(408, L.t("সময় শেষ")) : box[0];
    }

    public void addAuth(AuthL l) { authLs.add(l); if (auth != null) main.post(() -> l.on(auth)); }
    public void removeAuth(AuthL l) { authLs.remove(l); }
    public void watchFile(int id, FileL l) { if (l == null) fileLs.remove(id); else fileLs.put(id, l); }

    void onUpdate(TdApi.Object o) {
        switch (o.getConstructor()) {
            case TdApi.UpdateAuthorizationState.CONSTRUCTOR: {
                TdApi.AuthorizationState s = ((TdApi.UpdateAuthorizationState) o).authorizationState;
                auth = s;
                if (s instanceof TdApi.AuthorizationStateWaitTdlibParameters) sendParams();
                else if (s instanceof TdApi.AuthorizationStateReady) {
                    send(new TdApi.GetMe(), r -> { if (r instanceof TdApi.User) me = (TdApi.User) r; });
                } else if (s instanceof TdApi.AuthorizationStateClosed) {
                    me = null; main.post(this::start);
                }
                for (AuthL l : authLs) main.post(() -> l.on(s));
                break;
            }
            case TdApi.UpdateFile.CONSTRUCTOR: {
                TdApi.File f = ((TdApi.UpdateFile) o).file;
                FileL l = fileLs.get(f.id);
                if (l != null) l.on(f);
                break;
            }
            case TdApi.UpdateMessageSendSucceeded.CONSTRUCTOR: {
                TdApi.UpdateMessageSendSucceeded u = (TdApi.UpdateMessageSendSucceeded) o;
                Cb cb; synchronized (sendWait) { cb = sendWait.remove(u.oldMessageId); if (cb == null) sendEarly.put(u.oldMessageId, u.message); }
                if (cb != null) cb.on(u.message);
                break;
            }
            case TdApi.UpdateMessageSendFailed.CONSTRUCTOR: {
                TdApi.UpdateMessageSendFailed u = (TdApi.UpdateMessageSendFailed) o;
                Cb cb; synchronized (sendWait) { cb = sendWait.remove(u.oldMessageId); if (cb == null) sendEarly.put(u.oldMessageId, u.error); }
                if (cb != null) cb.on(u.error);
                break;
            }
            default: break;
        }
    }

    public void sendParams() {
        Prefs p = new Prefs(ctx);
        if (!p.hasKeys() || paramsSent) return;
        paramsSent = true;
        TdApi.SetTdlibParameters r = new TdApi.SetTdlibParameters();
        r.useTestDc = false;
        r.databaseDirectory = new File(ctx.getFilesDir(), "td").getAbsolutePath();
        r.filesDirectory = new File(ctx.getFilesDir(), "tdfiles").getAbsolutePath();
        r.databaseEncryptionKey = new byte[0];
        r.useFileDatabase = true; r.useChatInfoDatabase = true; r.useMessageDatabase = true; r.useSecretChats = false;
        r.apiId = p.apiId(); r.apiHash = p.apiHash();
        r.systemLanguageCode = "bn"; r.deviceModel = Build.MANUFACTURER + " " + Build.MODEL;
        r.systemVersion = "Android " + Build.VERSION.RELEASE; r.applicationVersion = "Meghghor 1.0";
        send(r, res -> {
            if (res instanceof TdApi.Error) { paramsSent = false; TdApi.Error e = (TdApi.Error) res;
                main.post(() -> UI.toast(ctx, "Telegram: " + e.message)); }
        });
    }

    // ------------------------------------------------------------------ storage channel
    /** Finds or creates the private channel that holds every file. Runs on a worker thread. */
    public long storageChat() {
        Prefs p = new Prefs(ctx);
        long id = p.storageChat();
        if (id != 0) {
            TdApi.Object r = call(new TdApi.GetChat(id), 20);
            if (r instanceof TdApi.Chat) return id;
        }
        for (int i = 0; i < 8; i++) {
            TdApi.Object r = call(new TdApi.LoadChats(new TdApi.ChatListMain(), 200), 30);
            if (r instanceof TdApi.Error) break;
        }
        TdApi.Object r = call(new TdApi.SearchChats(Config.STORAGE_TITLE, 20), 20);
        if (r instanceof TdApi.Chats) {
            for (long cid : ((TdApi.Chats) r).chatIds) {
                TdApi.Object ch = call(new TdApi.GetChat(cid), 20);
                if (ch instanceof TdApi.Chat && Config.STORAGE_TITLE.equals(((TdApi.Chat) ch).title)) { p.put("chat", cid); return cid; }
            }
        }
        TdApi.CreateNewSupergroupChat c = new TdApi.CreateNewSupergroupChat();
        c.title = Config.STORAGE_TITLE; c.isChannel = true; c.isForum = false; c.description = Config.STORAGE_MARK + L.t(" · মেঘঘর অ্যাপের ফাইল। এই চ্যানেল মুছবেন না।");
        TdApi.Object made = call(c, 40);
        if (made instanceof TdApi.Chat) { long cid = ((TdApi.Chat) made).id; p.put("chat", cid); return cid; }
        return 0;
    }

    // ------------------------------------------------------------------ upload one file as a document
    public interface Up { void progress(long done, long total); }

    /** Sends a local file to the storage chat and waits until Telegram confirms. Returns the sent Message or an Error. */
    public TdApi.Object upload(long chat, String path, String caption, String thumbPath, int tw, int th, Up up, long timeoutMin) {
        TdApi.InputMessageDocument d = new TdApi.InputMessageDocument();
        d.document = new TdApi.InputFileLocal(path);
        d.disableContentTypeDetection = true;
        d.caption = new TdApi.FormattedText(caption, new TdApi.TextEntity[0]);
        if (thumbPath != null) { TdApi.InputThumbnail t = new TdApi.InputThumbnail(); t.thumbnail = new TdApi.InputFileLocal(thumbPath); t.width = tw; t.height = th; d.thumbnail = t; }
        TdApi.SendMessage sm = new TdApi.SendMessage();
        sm.chatId = chat; sm.inputMessageContent = d;
        TdApi.MessageSendOptions o = new TdApi.MessageSendOptions(); o.disableNotification = true; o.fromBackground = true; sm.options = o;
        TdApi.Object r = call(sm, 60);
        if (!(r instanceof TdApi.Message)) return r;
        TdApi.Message tmp = (TdApi.Message) r;
        final TdApi.Object[] res = new TdApi.Object[1];
        CountDownLatch l = new CountDownLatch(1);
        TdApi.Object early;
        synchronized (sendWait) { early = sendEarly.remove(tmp.id); if (early == null) sendWait.put(tmp.id, x -> { res[0] = x; l.countDown(); }); }
        if (early != null) { res[0] = early; l.countDown(); }
        int fid = docFile(tmp) == null ? 0 : docFile(tmp).id;
        if (fid != 0 && up != null) watchFile(fid, f -> up.progress(f.remote.uploadedSize, f.size > 0 ? f.size : f.expectedSize));
        try { l.await(timeoutMin, TimeUnit.MINUTES); } catch (InterruptedException ignored) {}
        if (fid != 0) watchFile(fid, null);
        sendWait.remove(tmp.id);
        if (res[0] == null) {
            if (fid != 0) send(new TdApi.CancelPreliminaryUploadFile(fid), null);
            send(new TdApi.DeleteMessages(chat, new long[]{tmp.id}, true), null);
            return new TdApi.Error(408, L.t("আপলোড বাতিল / সময় শেষ"));
        }
        return res[0];
    }

    public static TdApi.File docFile(TdApi.Message m) {
        if (m == null || m.content == null) return null;
        if (m.content instanceof TdApi.MessageDocument) return ((TdApi.MessageDocument) m.content).document.document;
        if (m.content instanceof TdApi.MessageVideo) return ((TdApi.MessageVideo) m.content).video.video;
        if (m.content instanceof TdApi.MessageAudio) return ((TdApi.MessageAudio) m.content).audio.audio;
        if (m.content instanceof TdApi.MessagePhoto) { TdApi.PhotoSize[] s = ((TdApi.MessagePhoto) m.content).photo.sizes; return s.length == 0 ? null : s[s.length - 1].photo; }
        return null;
    }
    public static TdApi.File thumbFile(TdApi.Message m) {
        if (m == null || m.content == null) return null;
        if (m.content instanceof TdApi.MessageDocument) { TdApi.Thumbnail t = ((TdApi.MessageDocument) m.content).document.thumbnail; return t == null ? null : t.file; }
        if (m.content instanceof TdApi.MessageVideo) { TdApi.Thumbnail t = ((TdApi.MessageVideo) m.content).video.thumbnail; return t == null ? null : t.file; }
        if (m.content instanceof TdApi.MessagePhoto) { TdApi.PhotoSize[] s = ((TdApi.MessagePhoto) m.content).photo.sizes; return s.length == 0 ? null : s[0].photo; }
        return null;
    }
    public static String caption(TdApi.Message m) {
        if (m.content instanceof TdApi.MessageDocument) return ((TdApi.MessageDocument) m.content).caption.text;
        if (m.content instanceof TdApi.MessageVideo) return ((TdApi.MessageVideo) m.content).caption.text;
        if (m.content instanceof TdApi.MessageAudio) return ((TdApi.MessageAudio) m.content).caption.text;
        if (m.content instanceof TdApi.MessagePhoto) return ((TdApi.MessagePhoto) m.content).caption.text;
        return null;
    }
    public static String[] nameMime(TdApi.Message m) {
        if (m.content instanceof TdApi.MessageDocument) { TdApi.Document d = ((TdApi.MessageDocument) m.content).document; return new String[]{d.fileName, d.mimeType}; }
        if (m.content instanceof TdApi.MessageVideo) { TdApi.Video d = ((TdApi.MessageVideo) m.content).video; return new String[]{d.fileName.isEmpty() ? "video_" + m.id + ".mp4" : d.fileName, d.mimeType}; }
        if (m.content instanceof TdApi.MessageAudio) { TdApi.Audio d = ((TdApi.MessageAudio) m.content).audio; return new String[]{d.fileName.isEmpty() ? "audio_" + m.id + ".mp3" : d.fileName, d.mimeType}; }
        if (m.content instanceof TdApi.MessagePhoto) return new String[]{"photo_" + m.id + ".jpg", "image/jpeg"};
        return new String[]{"file_" + m.id, ""};
    }

    /** Downloads one file completely and returns its local path, or null. */
    public String download(int fileId, Up up) {
        if (up != null) watchFile(fileId, f -> up.progress(f.local.downloadedSize, f.size > 0 ? f.size : f.expectedSize));
        TdApi.Object r = call(new TdApi.DownloadFile(fileId, 16, 0, 0, true), 6 * 3600);
        watchFile(fileId, null);
        if (r instanceof TdApi.File && ((TdApi.File) r).local.isDownloadingCompleted) return ((TdApi.File) r).local.path;
        return null;
    }

    public void logout() { send(new TdApi.LogOut(), null); new Prefs(ctx).put("chat", 0L); }
}
