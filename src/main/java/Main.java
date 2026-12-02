import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;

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
           // Wait for connection from client.
           final Socket clientSocket = serverSocket.accept();
           // Handle each client on its own thread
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
      InputStream inputStream = clientSocket.getInputStream();
      OutputStream outputStream = clientSocket.getOutputStream();
      byte[] buffer = new byte[1024];
      int bytesRead;
      while ((bytesRead = inputStream.read(buffer)) != -1) {
        String data = new String(buffer, 0, bytesRead).toUpperCase();
        int index = 0;
        // one PONG for every PING found in this chunk
        while ((index = data.indexOf("PING", index)) != -1) {
          outputStream.write("+PONG\r\n".getBytes());
          outputStream.flush();
          index += 4;
        }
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
}