package cn.jpush.android.message;


import org.json.JSONException;
import org.json.JSONObject;

import java.io.Serializable;

public class EntityKey implements Serializable {

    private static final long serialVersionUID = -942487107643335186L;
    public String msg_id;
    public String override_msg_id;
    public int msgType = -1;

    public EntityKey(PushEntity entity) {
        msg_id = entity.messageId;
        override_msg_id = entity.overrideMessageId;
        msgType = entity.msgType;
    }

    public EntityKey() {

    }

    public EntityKey(String msgId, String overrideId, int msgtype) {
        msg_id = msgId;
        override_msg_id = overrideId;
        msgType = msgtype;
    }

    public static EntityKey parseEntityKey(JSONObject jsonObject) {
        String msg_id = jsonObject.optString("msg_id");
        String override_msg_id = jsonObject.optString("override_msg_id");
        int msgType = jsonObject.optInt("msg_type", -1);
        return new EntityKey(msg_id, override_msg_id, msgType);
    }

    public JSONObject toJson() {
        JSONObject jsonObject = new JSONObject();
        try {
            jsonObject.put("msg_id", msg_id);
            jsonObject.put("override_msg_id", override_msg_id);
            jsonObject.put("msg_type", msgType);
        } catch (JSONException e) {
//            e.printStackTrace();
        }
        return jsonObject;
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof EntityKey)) return false;
        EntityKey entity = (EntityKey) o;
        if (!safeEquals(this.msg_id, entity.msg_id)) {
            return false;
        }
        if (this.msgType != -1 && this.msgType != entity.msgType) {
            return false;
        }
        if (!safeEquals(this.override_msg_id, entity.override_msg_id)) {
            return false;
        }
        return true;
    }
    private static boolean safeEquals(String a, String b) {
        return (a == null && b == null) || (a != null && a.equals(b));
    }

    @Override
    public String toString() {
        return "EntityKey{" +
                "msg_id='" + msg_id + '\'' +
                ", override_msg_id='" + override_msg_id + '\'' +
                ", msgType=" + msgType +
                '}';
    }
}