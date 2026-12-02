import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

public class Main {
  public static void main(String[] args){
    // You can use print statements as follows for debugging, they'll be visible when running tests.
    System.out.println("Logs from your program will appear here!");

       ServerSocket serverSocket = null;
       int port = 6379;
       try {
         serverSocket = new ServerSocket(port);
         // Since the tester restarts your program quite often, setting SO_REUSEADDR
         // ensures that we don't run into 'Address already in use' errors
         serverSocket.setReuseAddress(true);

         // Keep accepting new clients forever
         while (true) {
           final Socket clientSocket = serverSocket.accept();
           new Thread(() -> handleClient(clientSocket)).start();
         }
       } catch (IOException e)
        {
         System.out.println("IOException: " + e.getMessage());
       } finally {
         try {
           if (serverSocket != null) {
             serverSocket.close();
           }
         } catch (IOException e) {
           System.out.println("IOException: " + e.getMessage());
         }
       }
  }

  private static void handleClient(Socket clientSocket) {
    try {
      DataInputStream in = new DataInputStream(
          new BufferedInputStream(clientSocket.getInputStream()));
      OutputStream outputStream = clientSocket.getOutputStream();

      String[] command;
      while ((command = readCommand(in)) != null) {
        if (command.length == 0) continue;

        // command names are case-insensitive
        String name = command[0].toUpperCase();
        switch (name) {
          case "PING":
            outputStream.write("+PONG\r\n".getBytes());
            break;
          case "ECHO":
            if (command.length >= 2) {
              outputStream.write(bulkString(command[1]));
            } else {
              outputStream.write("-ERR wrong number of arguments for 'echo' command\r\n".getBytes());
            }
            break;
          default:
            outputStream.write(("-ERR unknown command '" + command[0] + "'\r\n").getBytes());
        }
        outputStream.flush();
      }
    } catch (IOException e) {
      System.out.println("IOException: " + e.getMessage());
    } finally {
      try {
        clientSocket.close();
      } catch (IOException e) {
        System.out.println("IOException: " + e.getMessage());
      }
    }
  }

  // Reads one RESP command like *2\r\n$4\r\nECHO\r\n$3\r\nhey\r\n -> ["ECHO", "hey"]
  // Returns null when the client disconnects.
  private static String[] readCommand(DataInputStream in) throws IOException {
    String first = readLine(in);
    if (first == null) return null;

    // Fallback: plain text like "PING" (no RESP array)
    if (!first.startsWith("*")) {
      return first.trim().isEmpty() ? new String[0] : first.trim().split("\\s+");
    }

    int count = Integer.parseInt(first.substring(1));
    String[] parts = new String[count];
    for (int i = 0; i < count; i++) {
      String lenLine = readLine(in);          // e.g. "$4"
      if (lenLine == null) return null;
      int len = Integer.parseInt(lenLine.substring(1));
      byte[] data = new byte[len];
      in.readFully(data);                      // read exactly len bytes
      in.readByte();                           // skip \r
      in.readByte();                           // skip \n
      parts[i] = new String(data, StandardCharsets.UTF_8);
    }
    return parts;
  }

  // Reads bytes until \r\n and returns the text before it. null on disconnect.
  private static String readLine(InputStream in) throws IOException {
    StringBuilder sb = new StringBuilder();
    int b;
    while ((b = in.read()) != -1) {
      if (b == '\r') {
        in.read();                             // skip the \n
        return sb.toString();
      }
      sb.append((char) b);
    }
    return null;                               // connection closed
  }

  // "hey" -> $3\r\nhey\r\n
  private static byte[] bulkString(String s) {
    byte[] body = s.getBytes(StandardCharsets.UTF_8);
    byte[] header = ("$" + body.length + "\r\n").getBytes(StandardCharsets.UTF_8);
    byte[] result = new byte[header.length + body.length + 2];
    System.arraycopy(header, 0, result, 0, header.length);
    System.arraycopy(body, 0, result, header.length, body.length);
    result[result.length - 2] = '\r';
    result[result.length - 1] = '\n';
    return result;
  }
}