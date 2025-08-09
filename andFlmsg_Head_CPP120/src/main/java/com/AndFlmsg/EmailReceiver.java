package com.AndFlmsg;

// EmailReceiver.java
import static com.AndFlmsg.Processor.SendByRadioRaw;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.widget.Toast;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.mail.BodyPart;
import javax.mail.Folder;
import javax.mail.Message;
import javax.mail.MessagingException;
import javax.mail.NoSuchProviderException;
import javax.mail.Session;
import javax.mail.Store;
import javax.mail.internet.MimeMessage;
import javax.mail.internet.MimeMultipart;
import javax.mail.search.SearchTerm;
import javax.mail.search.FromStringTerm;

public class EmailReceiver {

    public static String convertMimeMultipartToString(MimeMultipart mimeMultipart) throws MessagingException, IOException {
        StringBuilder stringBuilder = new StringBuilder();
        int count = mimeMultipart.getCount();
        for (int i = 0; i < count; i++) {
            BodyPart bodyPart = mimeMultipart.getBodyPart(i);
            if (bodyPart.isMimeType("text/plain") || bodyPart.isMimeType("text/html")) {
                // Получаем содержимое части как строку
                stringBuilder.append(bodyPart.getContent().toString());
            } else {
                // Если не текст, то можно получить содержимое в виде InputStream
                InputStream inputStream = bodyPart.getInputStream();
                ByteArrayOutputStream result = new ByteArrayOutputStream();
                byte[] buffer = new byte[1024];
                int length;
                while ((length = inputStream.read(buffer)) != -1) {
                    result.write(buffer, 0, length);
                }
                stringBuilder.append(result.toString("UTF-8")); // Или другой charset
                result.close();

            }
        }
        return stringBuilder.toString();
    }

    public static void receiveLatestEmail() {
        String username = config.getPreferenceS("MY_EMAIL", "");

        String password = EmailSecurePreferences.getEmailPassword(); // EMAIL_PASSWORD
        if (password == null || password.isEmpty()) {
            new Handler(Looper.getMainLooper()).post(() ->
                    Toast.makeText(AndFlmsg.myContext, "Пароль не найден", Toast.LENGTH_LONG).show()
            );
            return;
        }

        String gate_username = config.getPreferenceS("GATE_EMAIL", "");

        new Thread(() -> {
            Properties props = new Properties();
            props.setProperty("mail.store.protocol", "imaps");
            Session session = Session.getDefaultInstance(props, null);

            try {
                Store store = session.getStore("imaps");
                store.connect("imap.gmail.com", username, password);

                Folder inbox = store.getFolder("INBOX");
                inbox.open(Folder.READ_ONLY);

                // Создаём условие поиска по отправителю
                SearchTerm fromTerm = new FromStringTerm(gate_username);

                // Ищем сообщения, соответствующие условию
                Message[] messages = inbox.search(fromTerm);

                Log.i("DIGIEMAIL", "Gate: " + gate_username);
                Log.i("DIGIEMAIL", "Len: " + messages.length);

                // // Выводим заголовки последних 5 писем
                // int count = Math.min(messages.length, 5);
                // Выводим заголовки последних 5 писем
                int count = 1;
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < count; i++) {
                    Message msg = messages[i];
//                    sb.append("From: ").append(msg.getFrom()[0]).append("\n");
                    sb.append("Subject: ").append(msg.getSubject()).append("\n");
                    sb.append("Sent: ").append(msg.getSentDate()).append("\n");

                    try {
                        Object content = msg.getContent();

                        new Handler(Looper.getMainLooper()).post(() -> {
                                    Log.i("DIGIEMAIL", content.getClass().getName());
                                    Log.i("DIGIEMAIL", content.toString());
                                }
                        );

                        if(content instanceof String) {
                            sb.append("Text: ").append((String)content).append("\n");
                        } else {
                            try {
                                sb.append("Text: ").append(convertMimeMultipartToString((MimeMultipart) content)).append("\n");
                            } catch (MessagingException e) {
                            }
                        }

                    } catch (IOException e) {

                    }

                    sb.append("\n");
                }

                inbox.close(false);
                store.close();

                final String result = sb.toString();
//                new Handler(Looper.getMainLooper()).post(() -> {
//                        Toast.makeText(AndFlmsg.myContext, result, Toast.LENGTH_LONG).show();
//                        Log.i("DIGIEMAIL", result);
//                    }
//                );

                SendByRadioRaw("\n\n" + result + "\n\n");

            } catch (NoSuchProviderException e) {
                Logger.getLogger(EmailReceiver.class.getName()).log(Level.SEVERE, null, e);
                showError("Provider error");
            } catch (MessagingException e) {
                Logger.getLogger(EmailReceiver.class.getName()).log(Level.SEVERE, null, e);
                showError("Ошибка подключения: " + e.getMessage());
            }
        }).start();
    }

    private static void showError(String message) {
        new Handler(Looper.getMainLooper()).post(() ->
                Toast.makeText(AndFlmsg.myContext, "Ошибка: " + message, Toast.LENGTH_LONG).show()
        );
    }
}