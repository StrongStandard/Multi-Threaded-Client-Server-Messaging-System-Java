package Testing;

import java.io.*;
import java.net.*;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

//This Class handles client requests (communication between client and server)
public class ServerTools {

	public class ClientHandler implements Runnable {
		final Socket clientSocket;
		String clientName;
		Integer clientID;
		public static int lobbySize = 0;
		public static String display = "";
		public static String coordinator;
		// using concurrent hash maps for multi-threaded systems
		public static ConcurrentHashMap<Integer, String> clientData = new ConcurrentHashMap<Integer, String>(); // Key = ID, Value = Client name
		public static ConcurrentHashMap<String, PrintWriter> clientOutputList = new ConcurrentHashMap<String, PrintWriter>(); // Key = Client name, Value = Output
		public static ConcurrentHashMap<String, String> clientIPList = new ConcurrentHashMap<String, String>(); // Key = Client name, Value = IP address
		public static ConcurrentHashMap<String, Integer> clientPortList = new ConcurrentHashMap<String, Integer>(); // Key = Client name, Value = Port number
		
		// Constructor
		public ClientHandler(Socket socket) {
			
			this.clientSocket = socket;
		}
		
		public void run() {
			PrintWriter output = null;
			BufferedReader input = null;
			try {
				
				// This part is for the output of the client (reads output stream)
				output = new PrintWriter(clientSocket.getOutputStream(),true);
				
				// This part is for the input from the client (reads incoming input)
				input = new BufferedReader( new InputStreamReader(clientSocket.getInputStream()));
				
				// Receive user name from the user and check if the name already exists in the database, if it does, reject it
				String line;
				line = input.readLine();
				if (clientOutputList.containsKey(line)) {
					while (clientOutputList.containsKey(line)) {
						output.println("This user name already exists");
						line = input.readLine();
					}
				}
				// Display usage to the user
				output.println("\n" + "Welcome: " + line + "\n");
				clientName = line;
				output.println("*USAGE*" + "\n");
				output.println("Type '/private' followed by name of the member to send private message." + "\n");
				output.println("Type '/private' followed by name of the coordinator and then type '/request' to display all active members and their details." + "\n");
				
				// Create a unique client ID (random 4 digit number)
				Integer randomNum = 0;
				while (randomNum < 1000) {
					randomNum = (int)(Math.random() * 10000); // 0 to 10000	
				}
				clientID = randomNum;
				
				// Store client name, ID, IP and port number the client databases
				clientData.put(clientID, clientName);
				clientOutputList.put(clientName, output);
				clientIPList.put(clientName, clientSocket.getInetAddress().getHostAddress());
				clientPortList.put(clientName, clientSocket.getPort());
				
				// Display name, ID, IP and port number of a client when joined
				System.out.println("Client name: " + clientName);
				System.out.println("Client ID: " + clientID);
				output.println("Your unique ID: " + clientID);
				System.out.println("IP address: " + clientSocket.getInetAddress().getHostAddress());
				System.out.println("Port number: " + clientSocket.getPort());
				System.out.println(" ");
			
				// If client is the first in lobby, let them know they are coordinator. Otherwise let them know who is current coordinator
				if (lobbySize == 0) {
					output.println("\n" + "You are the coordinator" + "\n");
					coordinator = clientName;
				}
				else {
					output.println("Current coordinator is: " + coordinator);
				}
				// increase the size of lobby when new client joins
				lobbySize ++;
				
				//Spawn thread that periodically checks if client is coordinator and 
				//sends the print display of current group members, their IDs, IPs and ports
				final PrintWriter tempOutput;
				tempOutput = output;
				Runnable users = new Runnable() {
				public void run() {
					if (coordinator.equalsIgnoreCase(clientName)) {
						// function that displays member data
						displayUsers();
						//System.out.println(display);
						tempOutput.println(display);
					    display = "";	
						}
					}
				};
					ScheduledExecutorService executor = Executors.newScheduledThreadPool(1);
					executor.scheduleAtFixedRate(users, 20, 20, TimeUnit.SECONDS);
				
				
				boolean found = false;
				while ((line = input.readLine()) != null) {
					// This part writes out the received message from client
					System.out.println("Server received message from " + clientName + ": " + line);
					
					if ("/private".equalsIgnoreCase(line)) {
						// Server receives the private name from a user
						String privateName = input.readLine();
						// Server reads the private message from a user
						line = input.readLine();
						
						// Send private message to a specific member
						for (Map.Entry<String,PrintWriter> mapElement : clientOutputList.entrySet()) {
							 String iteratedName = mapElement.getKey();
							 PrintWriter iteratedOutput = mapElement.getValue();
							 if (iteratedName.equalsIgnoreCase(privateName)) {
								 System.out.println("Server sending message from " + clientName + " to " + iteratedName + ": " + line);
								 iteratedOutput.println(clientName + "> " + line);
								 found = true;
								 if(iteratedName.equalsIgnoreCase(coordinator) && "/request".equalsIgnoreCase(line)) {
									 displayUsers();
									 output.println(display);
									 display = "";
								 	}
								 }
							 }
						
						if (found == false) {
							System.out.println("Test");
							output.println("User not found");
						}
						found = false;
					}
					else {
						// Broadcast message to all members in the lobby
						for (Map.Entry<String,PrintWriter> mapElement : clientOutputList.entrySet()) {
							 String iteratedName = mapElement.getKey();
							 PrintWriter iteratedOutput = mapElement.getValue();
							 if (!iteratedName.equalsIgnoreCase(clientName)) {
								 System.out.println("Server sending message from " + clientName + " to " + iteratedName + ": " + line);
								 iteratedOutput.println(clientName + "> " + line);
							 }
						 }
					}
				}
			}
			catch (IOException x) {
				x.printStackTrace();
			}
			finally {
				try {
					if (output != null) {
						output.close();
					}
					if (input != null) {
						input.close();
						// if client leaves, close the socket and remove client from the databases
						clientSocket.close();
						System.out.println(clientName + " disconnected");
						// reduce the size of lobby and remove the user from a user list
						lobbySize --; 
						clientData.remove(clientID);
						
						// if user is coordinator, and more then one users in the group, 
						// assign a new random coordinator from the available list of online members
						if (coordinator.equalsIgnoreCase(clientName) && clientData.size() > 0) {
							
							Object[] values = clientData.values().toArray();
							Integer randomNum = (int)(Math.random() * values.length);
							coordinator = (String) values[randomNum];
							for (Map.Entry<String,PrintWriter> mapElement : clientOutputList.entrySet()) {
								 String iteratedName = mapElement.getKey();
								 PrintWriter iteratedOutput = mapElement.getValue();
								 if (iteratedName.equalsIgnoreCase((String) coordinator)) {
									 iteratedOutput.println("\n" + "You are the new coordinator");
								 }
							}
						}
						clientOutputList.remove(clientName);
						clientIPList.remove(clientName);
						clientPortList.remove(clientName);
							
						
					}
						
				}
				catch(IOException x) {
					x.printStackTrace();
				}
			}
			
		}
		// iterate over all client data hash maps and pull the relevant information and append it to the cohesive display message
		static void displayUsers() {
			display = ("Active members: " + lobbySize + " / Coordinator: " + coordinator + "\n");
			for (Map.Entry<Integer, String> mapElement : clientData.entrySet()) {
				String iteratedName = mapElement.getValue();
				Integer iteratedID = mapElement.getKey();
				String iteratedIP = clientIPList.get(iteratedName);
				Integer iteratedPort = clientPortList.get(iteratedName);
				String cumulative = ("Member: " + iteratedName + " / ID: " + iteratedID + " / IP: " + iteratedIP + " / Port: " +  iteratedPort + "\n");
				display = display + cumulative;
			}
		}
		
	}
	
}
