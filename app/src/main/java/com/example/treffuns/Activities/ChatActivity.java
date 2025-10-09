package com.example.treffuns.Activities;

import android.annotation.SuppressLint;
import android.os.Bundle;
import android.util.Log;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.treffuns.R;
import com.example.treffuns.adapter.MessageRecyclerAdapter;
import com.example.treffuns.model.ChatMessageModel;
import com.example.treffuns.model.ChatroomModel;
import com.example.treffuns.model.TreffenModel;
import com.example.treffuns.utils.AndroidUtil;
import com.example.treffuns.utils.FirebaseUtil;
import com.firebase.ui.firestore.FirestoreRecyclerOptions;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.Query;

import java.util.Arrays;

public class ChatActivity extends AppCompatActivity {

    EditText messageInput;
    ImageButton backBtn;
    String chatRoomId;
    ImageButton sendMessageBtn;
    TextView meetingName;

    TreffenModel treffenModel;

    ChatroomModel chatroomModel;

    RecyclerView    recyclerView;

    MessageRecyclerAdapter adapter;

    @SuppressLint("MissingInflatedId")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_chat);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
        treffenModel = AndroidUtil.getTreffenModelFromIntent(getIntent());
        chatRoomId = treffenModel.getUserId();
        messageInput = findViewById(R.id.send_message_input);
        backBtn = findViewById(R.id.back_btn);
        sendMessageBtn = findViewById(R.id.message_send_brn);
        meetingName = findViewById(R.id.toolbar_name_meeting);
        recyclerView = findViewById(R.id.message_recycler_view);
        backBtn.setOnClickListener(v->{
            onBackPressed();
        });
        meetingName.setText(treffenModel.getTreffenName());

        sendMessageBtn.setOnClickListener(v->{
            String message = messageInput.getText().toString().trim();
            if(message.isBlank())
                return;
            sendMessageToUser(message);
        });
        getOrCreateChatroomModel();
        setupChatRecyclerview();
    }

    private void setupChatRecyclerview() {
        FirebaseUtil.getChatRoomMessageReference(chatRoomId).get().addOnCompleteListener(task -> {
            if (task.isSuccessful()){
                for (DocumentSnapshot doc: task.getResult().getDocuments()){
                    Log.i("TESTETSTE", doc.toObject(ChatMessageModel.class).getMessage() + doc.toObject(ChatMessageModel.class).getSenderId());
                }
            }
        });
        Query query = FirebaseUtil.getChatRoomMessageReference(chatRoomId)
                .orderBy("timestamp", Query.Direction.DESCENDING);

        FirestoreRecyclerOptions<ChatMessageModel> options =  new FirestoreRecyclerOptions
                .Builder<ChatMessageModel>().setQuery(query, ChatMessageModel.class).build();

        adapter = new MessageRecyclerAdapter(options, getApplicationContext());
        LinearLayoutManager manager = new LinearLayoutManager(this);
        manager.setReverseLayout(true);
        recyclerView.setLayoutManager(manager);
        recyclerView.setAdapter(adapter);
        adapter.startListening();
        adapter.registerAdapterDataObserver(new RecyclerView.AdapterDataObserver() {
            @Override
            public void onItemRangeInserted(int positionStart, int itemCount) {
                super.onItemRangeInserted(positionStart, itemCount);
                recyclerView.smoothScrollToPosition(0);
            }
        });
    }


    void sendMessageToUser(String message){
        chatroomModel.setLastMessageSenderId(FirebaseUtil.currentUserId());
        chatroomModel.setLastMessageTimestamp(Timestamp.now());
        FirebaseUtil.getChatRoomReference(chatRoomId).set(chatroomModel);
        ChatMessageModel chatMessageModel = new ChatMessageModel(message, FirebaseUtil.currentUserId(), Timestamp.now());
        FirebaseUtil.getChatRoomMessageReference(chatRoomId).add(chatMessageModel).addOnCompleteListener(task -> {
            if (task.isSuccessful()){
                messageInput.setText("");
            }
        });
    }
    void getOrCreateChatroomModel(){
        FirebaseUtil.getChatRoomReference(chatRoomId).get().addOnCompleteListener(task -> {
            if (task.isSuccessful()){
                chatroomModel = task.getResult().toObject(ChatroomModel.class);
                if (chatroomModel == null){
                    chatroomModel = new ChatroomModel(chatRoomId,
                            Arrays.asList(FirebaseUtil.currentUserId()),
                            Timestamp.now(),
                            "");
                    FirebaseUtil.getChatRoomReference(chatRoomId).set(chatroomModel);
                }else {
                    if (!chatroomModel.getUserIds().contains(FirebaseUtil.currentUserId())){
                        chatroomModel.getUserIds().add(FirebaseUtil.currentUserId());
                        FirebaseUtil.getChatRoomReference(chatRoomId).set(chatroomModel);
                    }
                }
            }
        });
    }

}
