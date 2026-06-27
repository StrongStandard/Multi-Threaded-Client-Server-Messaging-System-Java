package Testing;

import java.net.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

// This Class implements Client side and functionalities
class Client {
	static Socket socket = null;
	static PrintWriter output = null;
	static BufferedReader input = null;
	static Scanner sc = null;
	
	public static void main(String[] args) {
		//System.out.println("*** CLIENT ***");
		
		// establish connection with the server, via port and host number
		
		try {
			// Scan user input (create scanner object class)
			sc = new Scanner(System.in);
			// Keep prompting user until valid Ip and Port numbers typed
			while(true) {
				try {
					System.out.println("Type the valid IP address: ");
					String Ip = sc.nextLine();
					System.out.println("Type the valid port number: ");
					int port = Integer.parseInt(sc.nextLine());
					socket = new Socket(Ip, port);
				}
				catch(IllegalArgumentException e) {
					//System.out.println(e);
					}
				catch(UnknownHostException e) {
					//System.out.println(e);
				}
				catch(NoRouteToHostException e) {
					//System.out.println(e);
				}
				if (socket != null) {
					System.out.println("connected");
					break;
				}
				else {
					System.out.println("Invalid Ip address and/or port number");
		
				}
			}
			// Writing to server
			output = new PrintWriter(socket.getOutputStream(),true);
			
			// Reading from server 
			input = new BufferedReader( new InputStreamReader(socket.getInputStream()));

			
			// Create a user name, listen for the feedback from the server, if the chosen user name already exists, 
			// keep prompting user to choose a unique user name until server confirms it
			System.out.println("Enter your user name (no white-space allowed)");
			String name = sc.next();
			sc.nextLine();
			send_message_to_server(name);
			String feedback = input.readLine();
			System.out.println(feedback);
			if (name.equals("") || feedback.equalsIgnoreCase("This user name already exists")) {
			}
				while (name.equals("") || feedback.equalsIgnoreCase("This user name already exists")) {
					System.out.println("Enter your user name (no white-space allowed)");
					name = sc.next();
					sc.nextLine();
					send_message_to_server(name);
					feedback = input.readLine();
					System.out.println(feedback);
					
					
			}
			

			
			// spawn receiver thread with function run_receiver()
			Thread recieverThread = new Thread(new Runnable() {
			    @Override
			    public void run() {
			    	run_receiver();
			    }
			});  
			recieverThread.start();
			String msg;
			while (true) {
				msg = block_waiting_for_message_from_user("");
	
				if ("exit".equalsIgnoreCase(msg)) {
					break;
				}
				else if ("/private".equalsIgnoreCase(msg)){
					// Sending the user input to the server
					send_message_to_server(msg);
					msg = block_waiting_for_message_from_user("Type the user name ");
				}
				else if(msg.isBlank()) {
					while(msg.isBlank()) {
						System.out.println("Cannot be blank");
						msg = block_waiting_for_message_from_user("");
					}
				}
				// Sending the user input to the server
				send_message_to_server(msg);

			}
			
			// Close the scanner object and terminate all threads
			sc.close();
			System.out.println("Disconnected");
			System.exit(0);
			
			
			
		}
		catch (IOException e) {
			e.printStackTrace();
		}
	}
	
	static void run_receiver() {
		while (true) {
			block_waiting_for_message_from_server();
		}
	}
	
	static String block_waiting_for_message_from_user(String prompt_str) {
		if (!prompt_str.equals("")) {
			System.out.print(prompt_str + ": ");	
		}
		// read user user input
		String line = sc.nextLine();	
		return line;
	}
	
	static void send_message_to_server(String msg) {
		output.println(msg);
		output.flush();
	
	}
	
	static void block_waiting_for_message_from_server() {

		// Display what the server replied
		try {
			String reply = input.readLine();
			System.out.println(reply);
		} catch (IOException e) {
			e.printStackTrace();
		}
	}
}