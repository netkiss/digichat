package com.AndFlmsg;

import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;
import android.util.Log;

import java.util.Properties;
import java.net.UnknownHostException;
import java.net.SocketTimeoutException;
import java.net.InetSocketAddress;
import java.net.InetAddress;
import java.io.IOException;
import java.net.Socket;
import java.util.Date;

import javax.mail.Authenticator;
import javax.mail.Message;
import javax.mail.MessagingException;
import javax.mail.PasswordAuthentication;
import javax.mail.Session;
import javax.mail.Transport;
import javax.mail.internet.InternetAddress;
import javax.mail.internet.MimeMessage;

public class SmsSender {

    // =================================================================
    // 1. МЕТОД ОТПРАВКИ ПИСЬМА
    // =================================================================
    public static void sendEmail(String message) {
        String username = config.getPreferenceS("MY_PHONE", "");
        String recipient = config.getPreferenceS("GATE_TELEPHONE", "");

        new Thread(() -> {



        }).start();
    }
}