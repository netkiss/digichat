package com.AndFlmsg;

// EmailReceiver.java
import static com.AndFlmsg.Processor.SendByRadio;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.widget.Toast;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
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

public class SmsReceiver {

    public static String convertMimeMultipartToString(MimeMultipart mimeMultipart) throws MessagingException, IOException {
        StringBuilder stringBuilder = new StringBuilder();
        int count = mimeMultipart.getCount();

        Log.i("DIGIEMAIL", "Parts count: " + count);

        BodyPart bodyPart = mimeMultipart.getBodyPart(0);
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

        return stringBuilder.toString();
    }

    public static void sendByRadioLatestEmail() {
        String username = config.getPreferenceS("MY_PHONE", "");



        String gate_username = config.getPreferenceS("GATE_TELEPHONE", "");

        new Thread(() -> {
            Properties props = new Properties();
            props.setProperty("mail.store.protocol", "imaps");
            Session session = Session.getDefaultInstance(props, null);

            try {
                final String result = "Test sms text";

                SendByRadio(result, false);

            } catch (Exception e) {
                Logger.getLogger(SmsReceiver.class.getName()).log(Level.SEVERE, null, e);
                showError("Provider error");
            }
        }).start();
    }

    private static void showError(String message) {
        new Handler(Looper.getMainLooper()).post(() ->
                Toast.makeText(AndFlmsg.myContext, "Ошибка: " + message, Toast.LENGTH_LONG).show()
        );
    }
}