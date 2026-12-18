package br.com.sentraconnect.demo;
/** In-process OBD session shared by phone and Android Auto projection.
 * A connection must first be initiated from the phone app.
 * This does not provide background-service guarantees across process termination. */
final class ObdSession {
 private static volatile ObdLink current;
 private ObdSession(){}
 static synchronized void attach(ObdLink link){ObdLink old=current;current=link;if(old!=null&&old!=link)old.close();}
 static ObdLink get(){return current;}
 static synchronized void disconnect(){ObdLink old=current;current=null;if(old!=null)old.close();}
}
