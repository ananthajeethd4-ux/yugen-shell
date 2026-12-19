package dev.revaaa.shell;
class VoiceAgentTest {
    public static void main(String[] args){
        String[][] checks={{"What is my battery level?","status"},{"Start a focus session for 25 minutes","focus 25"},{"Hey SORA, open WhatsApp","open whatsapp"},{"SORA, open memories","recall"},{"Switch to founder mode","mode founder"},{"Stop focus","focus stop"},{"Run rm -rf /",""},{"What is quantum mechanics?",""},{"Open camera","open camera"}};
        for(String[] c:checks)if(!VoiceAgent.command(c[0]).equals(c[1]))throw new AssertionError(c[0]+" => "+VoiceAgent.command(c[0]));System.out.println("PASS "+checks.length+" voice intent checks");
    }
}
