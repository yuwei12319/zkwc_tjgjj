package com.core.utils;

import com.jcraft.jsch.Channel;
import com.jcraft.jsch.ChannelSftp;
import com.jcraft.jsch.ChannelSftp.LsEntry;
import com.jcraft.jsch.JSchException;
import com.jcraft.jsch.Session;
import com.jcraft.jsch.SftpException;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.PrintStream;
import java.util.Vector;

public class FileSender
{
  private Session session;

  public FileSender(Session session)
  {
    this.session = session;
  }

  public ChannelSftp openChannelSftp(Session session) {
    ChannelSftp channelSftp = null;
    try {
      Channel channel = session.openChannel("sftp");
      channel.connect();
      channelSftp = (ChannelSftp)channel;
    } catch (JSchException e) {
      e.printStackTrace();
    }
    return channelSftp;
  }

  public boolean isChangeedDirectory(String path, ChannelSftp channelSftp) {
    try {
      channelSftp.cd(path);
      return true;
    } catch (Exception e) {
      System.out.println("[ERROR] " + path + ": No such directory");
    }
    return false;
  }

  public boolean upload(String directory, File uploadFile) {
    boolean isUploaded = false;
    ChannelSftp channelSftp = openChannelSftp(this.session);
    if (isChangeedDirectory(directory, channelSftp)) {
      isUploaded = uploadFile(directory, uploadFile, channelSftp);
    }
    return isUploaded;
  }

  private boolean uploadFile(String directory, File uploadFile, ChannelSftp channelSftp)
  {
    boolean isUploadedFile = false;
    try {
      channelSftp.put(new FileInputStream(uploadFile), 
        uploadFile.getName());
      isUploadedFile = isFileUploaded(directory, uploadFile, channelSftp);
    } catch (Exception e) {
      System.out.println("[ERROR] " + e.getMessage());
    }
    return isUploadedFile;
  }

  private boolean isFileUploaded(String directory, File uploadFile, ChannelSftp channelSftp)
    throws SftpException
  {
    boolean isFileUploaded = false;
    Vector<ChannelSftp.LsEntry> files = channelSftp.ls(directory);
    for (ChannelSftp.LsEntry file : files) {
      isFileUploaded |= isFileExist(uploadFile, file);
    }
    return isFileUploaded;
  }

  private boolean isFileExist(File uploadFile, ChannelSftp.LsEntry file) {
    return uploadFile.getName().equals(file.getFilename());
  }

  public static void main(String[] args)
  {
    try
    {
      Session session = ShellUtils.getSession("root", "123456", "192.168.59.128");
      FileSender fileSender = new FileSender(session);
      String shell = "#!/bin/bash \n echo 'Hello World !' ";
      File file = new File("d://test22.sh");
      inputstream2File(string2InputStream(shell), file);
//      isUploaded = fileSender.upload("/home/zhanglq", file);
    }
    catch (Exception e)
    {
      boolean isUploaded;
      e.printStackTrace();
    }
  }

  public static InputStream string2InputStream(String str)
  {
    ByteArrayInputStream stream = new ByteArrayInputStream(str.getBytes());
    return stream;
  }

  public static void inputstream2File(InputStream ins, File file) {
    OutputStream os = null;
    try {
      os = new FileOutputStream(file);
    }
    catch (FileNotFoundException e) {
      e.printStackTrace();
    }
    int bytesRead = 0;
    byte[] buffer = new byte[8192];
    try {
      while ((bytesRead = ins.read(buffer, 0, 8192)) != -1) {
        os.write(buffer, 0, bytesRead);
      }
      os.close();
      ins.close();
    }
    catch (IOException e) {
      e.printStackTrace();
    }
  }
}
