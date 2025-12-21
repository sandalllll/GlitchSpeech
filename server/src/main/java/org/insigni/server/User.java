package org.insigni.server;

import java.nio.channels.SocketChannel;

public class User
{
    public SocketChannel sock;
    public byte[] name;
    public User(SocketChannel s)
    {
        sock = s;
        name = null;
    }
}