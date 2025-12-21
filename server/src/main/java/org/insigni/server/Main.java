package org.insigni.server;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.lang.Thread;
import java.net.InetSocketAddress;
import java.nio.ByteBuffer;
import java.nio.channels.NotYetConnectedException;
import java.nio.channels.ServerSocketChannel;
import java.nio.channels.SocketChannel;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Scanner;

public class Main
{
    private static Logger logger = LoggerFactory.getLogger(Main.class);

    private static volatile boolean run;
    private static int port;

    private static void servLoop()
    {
        if (!UserChecker.Init())
            logger.debug("Failed to init database.");
        //System.out.println("Error: failed to init database.");
        ServerSocketChannel ssc;
        try
        {
            ssc = ServerSocketChannel.open();
            ssc.configureBlocking(false);
            ssc.bind(new InetSocketAddress(port));
        }
        catch (IllegalArgumentException _)
        {
            logger.debug("Server socket illegal argument.");
            return;
        }
        catch (IOException _)
        {
            logger.debug("Server socket channel creation error.");
            return;
        }

        ByteBuffer buffer = ByteBuffer.allocate(64);

        ArrayList<User> users = new ArrayList<>();

        while (run)
        {
            while (true)
            {
                try
                {
                    SocketChannel tmpUser = ssc.accept();
                    if (tmpUser == null)
                        break;
                    tmpUser.configureBlocking(false);
                    users.add(new User(tmpUser));
                }
                catch (IOException _)
                {
                    logger.info("One user was not accepted.");
                    break;
                }
            }

            for (int i = 0; i < users.size(); i++)
            {
                if (users.get(i).name == null)
                {
                    try
                    {
                        int readed = users.get(i).sock.read(buffer);
                        if (readed == 0)
                            continue;
                        if (readed != 16)
                            throw new IOException();
                        buffer.flip();
                        byte[] binData = new byte[16]; buffer.get(binData);
                        if (!UserChecker.CheckUser(
                                new String(Arrays.copyOfRange(binData,0,6), StandardCharsets.UTF_8),
                                new String(Arrays.copyOfRange(binData,6,16), StandardCharsets.UTF_8)))
                            throw new IOException();
                        buffer.clear();
                        users.get(i).name = Arrays.copyOf(binData, 6);
                        logger.info("User {} added as {}", new String(users.get(i).name, StandardCharsets.UTF_8), i);
                    }
                    catch (NotYetConnectedException _) {buffer.clear();}
                    catch (IOException _)
                    {
                        try {users.get(i).sock.close();} catch (IOException _) {}
                        users.remove(i);
                        i--;
                        buffer.clear();
                        continue;
                    }
                }
                else
                {
                    try
                    {
                        int readed;
                        if ((readed = users.get(i).sock.read(buffer)) == 0)
                            continue;
                        if (readed == -1) throw new IOException();
                        buffer.flip();
                        byte[] binData = new byte[buffer.limit()]; buffer.get(binData);
                        buffer.clear();
                        logger.info("User {} writes: {}", i, new String(binData, StandardCharsets.UTF_8));
                        if (binData.length > 52)
                        {
                            byte[] tmp = new byte[58];
                            System.arraycopy(users.get(i).name                   , 0, tmp, 0, 6);
                            System.arraycopy(Arrays.copyOf(binData, 52), 0, tmp, 6, 52);
                            binData = tmp;
                        }
                        else
                        {
                            byte[] tmp = new byte[binData.length + 6];
                            System.arraycopy(users.get(i).name, 0, tmp, 0, 6);
                            System.arraycopy(binData, 0, tmp, 6, binData.length);
                            binData = tmp;
                        }
                        buffer.put(binData);
                        buffer.flip();

                        for (int j = 0; j < users.size(); j++)
                        {
                            if (i == j)
                                continue;
                            try
                            {
                                users.get(j).sock.write(buffer);
                            }
                            catch (IOException _)
                            {
                                logger.info("User {} is lost now", i);
                                try { users.get(j).sock.close(); } catch (IOException _) {}
                                users.remove(j);
                                if (j < i)
                                    i--;
                                j--;
                                continue;
                            }
                            buffer.rewind();
                        }
                        buffer.clear();
                    }
                    catch (NotYetConnectedException _) {buffer.clear();}
                    catch (IOException _)
                    {
                        logger.info("User {} is lost now", i);
                        try {users.get(i).sock.close();} catch (IOException _) {}
                        users.remove(i);
                        i--;
                        buffer.clear();
                        continue;
                    }
                }
            }

            try {Thread.sleep(63);} catch (InterruptedException _) {}
        }

        for (User user : users)
        {
            try {user.sock.close();} catch (IOException _) {}
        }

        try {ssc.close();} catch (IOException _) {}
        UserChecker.Release();
    }

    public static void main(String[] args)
    {
        run = true;
        Thread cycle = new Thread(Main::servLoop);
        Scanner enter = new Scanner(System.in);
        System.out.println("Enter port.");
        try
        {
            port = Integer.parseInt(enter.nextLine());
        }
        catch (NumberFormatException _)
        {
            port = -1;
        }
        System.out.println("Press enter to terminate gracefully.");
        cycle.start();
        enter.nextLine();
        run = false;
        try
        {
            cycle.join();
        }
        catch (InterruptedException _)
        {
            logger.debug("Stop join interrupted");
        }
    }
}