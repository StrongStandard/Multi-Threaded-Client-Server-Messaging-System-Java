package Testing;

import java.io.*;
import java.net.*;



public class Server extends ServerTools {
	// Initialize socket and input stream
	private Socket socket = null;
	private ServerSocket server = null;
	
	public Server(int port) {
		//System.out.println("*** SERVER ***");

		try {
			// Initialize listening on given port
			server = new ServerSocket(port);
			server.setReuseAddress(true);
			
			System.out.println("Server started");
			System.out.println("Waiting for the client...");
			System.out.println(" ");
			
			
			// this part enables infinite listening for client requests
			while (true) {
				// Assign an instance of a socket to a new client (socket object to receive incoming requests)
				
				socket = server.accept();
				Socket client = socket;
				
				// This part displays that a new client is connected to the server
				System.out.println("New client accepted " + client.getInetAddress().getHostAddress());
				// This part creates a new thread object
				ClientHandler clientThread = new ClientHandler(client);
				
				// Handles the client thread separately
				new Thread(clientThread).start();
			}
		}
		catch(IOException e) {
			e.printStackTrace();
		}
		finally {
			if (server != null ) {
				try {
					server.close();
				}
				catch(IOException e) {
					e.printStackTrace();
				}
			}
		}
	}
	  public static void main(String[] args) {
		Server server = new Server(5005);
		
	}
}