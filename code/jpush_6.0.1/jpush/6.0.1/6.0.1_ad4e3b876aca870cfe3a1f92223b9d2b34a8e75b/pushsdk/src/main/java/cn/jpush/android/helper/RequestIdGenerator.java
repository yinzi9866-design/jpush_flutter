package cn.jpush.android.helper;

public class RequestIdGenerator {
    private static long requestId = 1;

    public static long generatorRequstId(){
        requestId++;
        if(requestId>=Integer.MAX_VALUE){
            requestId = 1;
        }
        return requestId;
    }
}
