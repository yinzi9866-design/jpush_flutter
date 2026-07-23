package cn.jpush.android.local;

import java.nio.ByteBuffer;

public class JPushResponse {
    public int cmd;
    public long rid;
    public long rquestId;
    public ByteBuffer body;

    public JPushResponse(int cmd, long rid, long requestId,ByteBuffer body) {
        this.cmd = cmd;
        this.rid = rid;
        this.body = body;
        this.rquestId = requestId;
    }

    protected void parseBody(){

    }

    public int getCmd() {
        return cmd;
    }

    public void setCmd(int cmd) {
        this.cmd = cmd;
    }

    public long getRid() {
        return rid;
    }

    public void setRid(long rid) {
        this.rid = rid;
    }

    public ByteBuffer getBody() {
        return body;
    }

    public void setBody(ByteBuffer body) {
        this.body = body;
    }
    public long getRquestId() {
        return rquestId;
    }
    public void setRquestId(long rquestId) {
        this.rquestId = rquestId;
    }

    @Override
    public String toString() {
        return "JPushResponse{" +
                "cmd=" + cmd +
                ", rid=" + rid +
                ", rquestId=" + rquestId +
                '}';
    }
}
