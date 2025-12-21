package org.inisigni.client;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.stage.WindowEvent;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.ByteBuffer;
import java.nio.channels.SocketChannel;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

public class Launcher
{
    public static void main(String[] args)
    {
        cycle = new Thread(Launcher::clieLoop);
        cycle.start();
        Application.launch(GCApplication.class, args);
    }

    private volatile static boolean run = true;
    private static Thread cycle;

    private static void waitUntilStop()
    {
        while (run)
        {
            GCController.GetAddWritten(null);
            try {Thread.sleep(1000);} catch (InterruptedException _) {}
        }
    }

    private static SocketChannel channelReset(SocketChannel clientChannel)
    {
        try {clientChannel.close();} catch (IOException _) {}
        try {clientChannel = SocketChannel.open();} catch (IOException _)
        {
            return null;
        }
        return clientChannel;
    }

    private static void clieLoop()
    {
        String written = "\n\n\n\n\n\n\n\n\n\n\n\n\n\n\n\n\n\nSERVERIP PORT NAME (6 chars) PASSWORD (10 chars)";
        boolean failed = false;
        boolean connected = false;
        SocketChannel clientChannel = null;
        try
        {
            clientChannel = SocketChannel.open();
        }
        catch (IOException _)
        {
            written = written.substring(written.indexOf('\n')+1) + "\nError: failed to init client socket.";
            failed = true;
        }

        if (failed)
        {
            while (run)
            {
                if (!GCController.GetAddWritten(null).isEmpty())
                {
                    GCController.SetTextAsync(written);
                    break;
                }

                try {Thread.sleep(63);} catch (InterruptedException _) {}
            }
            waitUntilStop();
            return;
        }

        ByteBuffer buffer = ByteBuffer.allocate(64);

        while (run)
        {
            String[] toProcess = Arrays.stream(GCController.GetAddWritten(null).split("\n"))
                    .filter(s -> !s.isEmpty())
                    .toArray(String[]::new);

            for (int i = 0; i < toProcess.length; i++)
            {
                if (connected)
                {
                    buffer.put(toProcess[i].getBytes(StandardCharsets.UTF_8));
                    buffer.flip();
                    try
                    {
                        clientChannel.write(buffer);
                    }
                    catch (IOException _)
                    {
                        buffer.clear();
                        connected = false;
                        GCController.SetTextAsync(written = written.substring(written.indexOf('\n') + 1) + "\nDisconnected or password is incorrect.");
                        if ((clientChannel = channelReset(clientChannel)) == null)
                        {
                            GCController.SetTextAsync(written = written.substring(written.indexOf('\n') + 1) + "\nError: failed to init client socket.");
                            waitUntilStop();
                            return;
                        }
                        continue;
                    }
                    buffer.clear();
                    GCController.SetTextAsync(written = written.substring(written.indexOf('\n') + 1) + '\n' + toProcess[i]);
                }
                else
                {
                    String[] arguments = Arrays.stream(toProcess[i].split(" ")).filter(s -> !s.isEmpty()).toArray(String[]::new);
                    int port;
                    if (arguments.length == 4)
                    {
                        try
                        {
                            port = Integer.parseInt(arguments[1]);
                        }
                        catch (NumberFormatException _)
                        {
                            port = -1;
                        }
                    }
                    else
                        port = -1;
                    if ((port == -1) || (arguments[2].length() != 6) || (arguments[3].length() != 10)) {
                        GCController.SetTextAsync(written = written.substring(written.indexOf('\n') + 1) + "\nCommand syntax is incorrect.");
                        break;
                    }

                    try {clientChannel.configureBlocking(true);} catch (IOException _) {}
                    try
                    {
                        clientChannel.connect(new InetSocketAddress(arguments[0], port));
                    }
                    catch (IOException _)
                    {
                        GCController.SetTextAsync(written = written.substring(written.indexOf('\n') + 1) + "\nIP&PORT is unreachable or does not exist.");
                        try {clientChannel.configureBlocking(false);} catch (IOException _) {}
                        break;
                    }
                    try {clientChannel.configureBlocking(false);} catch (IOException _) {}

                    byte[] binData = new byte[16];
                    System.arraycopy(arguments[2].getBytes(StandardCharsets.UTF_8), 0, binData, 0, 6);
                    System.arraycopy(arguments[3].getBytes(StandardCharsets.UTF_8), 0, binData, 6, 10);
                    buffer.put(binData);
                    buffer.flip();
                    try
                    {
                        clientChannel.write(buffer);
                    }
                    catch (IOException _)
                    {
                        GCController.SetTextAsync(written = written.substring(written.indexOf('\n') + 1) + "\nFailed to connect.");
                        if ((clientChannel = channelReset(clientChannel)) == null)
                        {
                            GCController.SetTextAsync(written = written.substring(written.indexOf('\n') + 1) + "\nError: failed to init client socket.");
                            waitUntilStop();
                            return;
                        }
                        buffer.clear();
                        continue;
                    }
                    buffer.clear();
                    connected = true;
                }
            }

            if (connected)
            {
                while (true)
                {
                    try
                    {
                        int readed;
                        if ((readed = clientChannel.read(buffer)) == 0)
                        {
                            buffer.clear();
                            break;
                        }
                        if (readed == -1) throw new IOException();
                    }
                    catch (IOException _)
                    {
                        buffer.clear();
                        connected = false;
                        GCController.SetTextAsync(written = written.substring(written.indexOf('\n') + 1) + "\nDisconnected or password is incorrect.");
                        if ((clientChannel = channelReset(clientChannel)) == null)
                        {
                            GCController.SetTextAsync(written = written.substring(written.indexOf('\n') + 1) + "\nError: failed to init client socket.");
                            waitUntilStop();
                            return;
                        }
                        break;
                    }
                    buffer.flip();
                    byte[] dataBin = new byte[buffer.limit()]; buffer.get(dataBin);
                    buffer.clear();
                    GCController.SetTextAsync(written = written.substring(written.indexOf('\n') + 1) + "\n<" +
                            new String(Arrays.copyOfRange(dataBin, 0, 6), StandardCharsets.UTF_8) + '>' +
                            new String(Arrays.copyOfRange(dataBin, 6, dataBin.length), StandardCharsets.UTF_8));
                }
            }

            try {Thread.sleep(63);} catch (InterruptedException _) {}
        }
    }

    public static void cycleStop(WindowEvent windowEvent)
    {
        run = false;
        try {cycle.join();} catch (InterruptedException _) {}
        Platform.exit();
    }
}
