package cn.jpush.android.api;

import org.json.JSONException;
import org.json.JSONObject;

public class InAppSlotParams {
    public int sequence=0;
    public String adSlot="";//广告位
    public String adEvent="";//广告事件

    public interface SLOT_KEY{
        String SEQ = "sequence";
        String SLOT = "slot";
        String EVENT = "event";
    }

    public static Builder builder() { return new Builder(); }

    @Override
    public String toString() {
        return "InAppSlotParams{" +
                "sequence=" + sequence +
                ", adSlot='" + adSlot + '\'' +
                ", adEvent='" + adEvent + '\'' +
                '}';
    }

    public String toJSONString(){
        JSONObject json = new JSONObject();
        try {
            json.put(SLOT_KEY.SEQ, sequence);
            json.put(SLOT_KEY.SLOT, adSlot);
            json.put(SLOT_KEY.EVENT, adEvent);
        } catch (JSONException e) {
        }

        return json.toString();
    }

    public static InAppSlotParams parseJSONString(String jsonParams){
        InAppSlotParams params = new InAppSlotParams();
        try {
            JSONObject JSON = new JSONObject(jsonParams);
            params.sequence = JSON.optInt(SLOT_KEY.SEQ, 0);
            params.adSlot = JSON.optString(SLOT_KEY.SLOT, "");
            params.adEvent = JSON.optString(SLOT_KEY.EVENT, "");
        }catch (Throwable t){
        }

        return params;
    }

    public static class Builder {
        InAppSlotParams params = new InAppSlotParams();

        public Builder setSequence(int sequence){
            params.sequence = sequence;
            return this;
        }

        //设置广告位
        public Builder setAdSlot(String slot){
            params.adSlot = slot;
            return this;
        }

        //设置广告事件
        public Builder setAdEvent(String event){
            params.adEvent = event;

            return this;
        }

        public InAppSlotParams build(){
            return this.params;
        }
    }
}
