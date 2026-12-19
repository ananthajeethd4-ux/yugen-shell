package dev.revaaa.shell;
import android.content.*;
import android.os.*;
import android.speech.*;
import android.speech.tts.*;
import java.util.*;
/** Foreground push-to-talk only. Explicit offline recognizer; no remote-recognition fallback. */
final class VoiceSession {
    interface Callback { void state(String text); void result(String transcript); }
    private final Context context;
    private final Callback callback;
    private SpeechRecognizer recognizer;
    private TextToSpeech tts;
    private boolean closed, speakingReady;
    private int generation;
    private final Handler handler=new Handler(Looper.getMainLooper());
    VoiceSession(Context context,Callback callback){
        this.context=context;this.callback=callback;
        try {tts=new TextToSpeech(context.getApplicationContext(),status->handler.post(()->{
            if(closed||tts==null||status!=TextToSpeech.SUCCESS)return;
            try {
                Set<Voice> voices=tts.getVoices();if(voices==null)return;
                for(Voice voice:voices)if(!voice.isNetworkConnectionRequired()&&voice.getLocale().getLanguage().equals("en")&&(voice.getFeatures()==null||!voice.getFeatures().contains("notInstalled"))){
                    speakingReady=tts.setVoice(voice)==TextToSpeech.SUCCESS;break;
                }
            }catch(Exception ignored){}
        }));}catch(Exception ignored){}
    }
    void listen(){
        if(closed)return;stop();if(tts!=null)tts.stop();
        final int token=generation;
        if(!SpeechRecognizer.isOnDeviceRecognitionAvailable(context)){callback.state("Offline speech recognition is unavailable. Type below instead.");return;}
        try{
            recognizer=SpeechRecognizer.createOnDeviceSpeechRecognizer(context);
            recognizer.setRecognitionListener(new RecognitionListener(){
                private boolean valid(){return !closed&&generation==token;}
                public void onReadyForSpeech(Bundle b){if(valid())callback.state("Listening… speak now");}
                public void onBeginningOfSpeech(){}
                public void onRmsChanged(float rms){}
                public void onBufferReceived(byte[] b){}
                public void onEndOfSpeech(){if(valid())callback.state("Recognizing on device…");}
                public void onError(int error){if(valid()){stop();callback.state("Speech unavailable ("+error+"). Try again or type.");}}
                public void onResults(Bundle bundle){if(!valid())return;ArrayList<String> list=bundle.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);stop();if(list!=null&&!list.isEmpty())callback.result(list.get(0));else callback.state("No speech recognized.");}
                public void onPartialResults(Bundle b){}
                public void onEvent(int event,Bundle b){}
            });
            Intent i=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM).putExtra(RecognizerIntent.EXTRA_LANGUAGE,"en-IN").putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE,true).putExtra(RecognizerIntent.EXTRA_MAX_RESULTS,1);
            callback.state("Starting microphone…");recognizer.startListening(i);
            handler.postDelayed(()->{if(!closed&&generation==token){stop();callback.state("Listening timed out. Tap to try again.");}},15000);
        }catch(Exception e){stop();callback.state("Could not start offline speech. Type below instead.");}
    }
    void speak(String text){if(!closed&&speakingReady&&tts!=null)tts.speak(text,TextToSpeech.QUEUE_FLUSH,null,"reply");}
    void stop(){generation++;if(recognizer!=null){try{recognizer.cancel();}catch(Exception ignored){}try{recognizer.destroy();}catch(Exception ignored){}recognizer=null;}}
    void pause(){stop();if(tts!=null)tts.stop();}
    void close(){closed=true;pause();handler.removeCallbacksAndMessages(null);if(tts!=null){tts.shutdown();tts=null;}}
}
