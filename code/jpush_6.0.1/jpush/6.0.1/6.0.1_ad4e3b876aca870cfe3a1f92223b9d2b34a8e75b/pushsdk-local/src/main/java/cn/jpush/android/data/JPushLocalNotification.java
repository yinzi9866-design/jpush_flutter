package cn.jpush.android.data;

import android.net.ParseException;
import android.text.TextUtils;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.Serializable;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

import cn.jpush.android.helper.Logger;
import cn.jpush.android.message.PushEntity;

import static android.text.TextUtils.isEmpty;

public class JPushLocalNotification implements Serializable {
	
	/**
	 * 
	 */
	private static final long serialVersionUID = 1472982106750878137L;
	
	  private int type = 1;
	  private String date = "";
	  private String hour = "00";
	  private String min = "00";
	  
	  private long broadCastTime = 0L;
	  
	  private String content;
	  private String title;
	  private String extras;
	  private long builderId;
	  private long notificationId = 1;
	 
	  private int notificationOnly = 1;
	  private String overrideMessageId = "";
	  private String contentType = "";

	  private int priority = 0;
	  private String category = "";
	  private String channelId = "";
	  /**
	   * 
	   *"m_content": {
	   *"n_extras": {},
	   *"n_content": "asdasd", 
	   *"n_flag": 1, 
	   *"ad_t": 0
	   *},
	   */
	  public String toJSON(){
		  JSONObject obj = new JSONObject();
		  try {
			JSONObject nContent = new JSONObject();
			if(!isEmpty(extras)){
				JSONObject nExtras = new JSONObject(extras);
				nContent.put(PushEntity.KEY_NOTIFICATION_EXTRAS, nExtras);
			}

			nContent.put(PushEntity.KEY_NOTI_PRIORITY, priority);
			putStringIntoJSONObject(PushEntity.KEY_NOTI_CATEGORY, category, nContent);
			putStringIntoJSONObject(PushEntity.KEY_NOTI_CHANNEL_ID, channelId, nContent);

			putStringIntoJSONObject(PushEntity.KEY_NOTI_CONTENT, content, nContent);
			putStringIntoJSONObject(PushEntity.KEY_NOTI_TITLE, title, nContent);
			putStringIntoJSONObject(PushEntity.KEY_NOTI_CONTENT, content, nContent);
			nContent.put(PushEntity.KEY_MSG_TYPE, 0);
			
			obj.put(PushEntity.KEY_MESSAGE_BODY_CONTENT, nContent);
			
			putStringIntoJSONObject(PushEntity.KEY_MESSAGE_ID_V2, "" + notificationId, obj);
			putStringIntoJSONObject(PushEntity.KEY_CONTENT_TYPE, contentType, obj);
			putStringIntoJSONObject(PushEntity.KEY_OVERRIDE_MESSAGE_ID, overrideMessageId, obj);
			
			obj.put(PushEntity.KEY_NOTIFICATION_ONLY, notificationOnly);
			obj.put(PushEntity.KEY_NOTIFICATION_ONLY_ID, builderId);
			obj.put(PushEntity.KEY_PROTOCOL_VERSION, PushEntity.MESSAGE_V3);
			obj.put(PushEntity.KEY_NOTIFICATION_TYPE, 1) ;
			
		} catch (JSONException e) {
//			e.printStackTrace();
		}
		return obj.toString();
	  }
	  
	  private void putStringIntoJSONObject(String key, String str, JSONObject obj) throws JSONException {
		  if(!isEmpty(str)){
			  obj.put(key, str);
		  }
	  }
	  //当初开放接口时用了long，实际上notificationId只支持int，这里强转一次
	  public void setNotificationId(long notificationId){
		  this.notificationId = (int)notificationId;
	  }
	  
	  public long getNotificationId(){
		  return this.notificationId;
	  }
	  
	  public void setBroadcastTime(long broadCastTime){
		  this.broadCastTime = broadCastTime;
	  }
	  public void setBroadcastTime(Date date){
		  this.broadCastTime = date.getTime();
	  }
	  public void setBroadcastTime(int year, int month, int day, int hour, int minute, int second){

		  if (year < 0 || month < 1 || month > 12 || day < 1 || day > 31
				  || hour < 0 || hour > 23 || minute < 0 || minute > 59
				  || second < 0 || second > 59) {
			  Logger.ee("JPushLocalNotification", "Set time fail! Please check your args!");
			  return;
		  }

		  Calendar cal = Calendar.getInstance();
		  cal.set(year, month - 1, day, hour, minute, second);

		  Date date = cal.getTime();
		  long curMis = System.currentTimeMillis();
		  if(date.getTime() < curMis){
			  this.broadCastTime = curMis;
		  }else{
			  this.broadCastTime = date.getTime();
		  }
	  }
	  
	  public long getBroadcastTime(){
		  return this.broadCastTime;
	  }
	  
	  public void setExtras(String extras){
		  this.extras = extras;
	  }
	  
	  public String getExtras(){
		  return this.extras;
	  }
	  
	  protected int getType()
	  {
	    return this.type;
	  }
	  
	  protected void setType(int paramInt)
	  {
	    this.type = paramInt;
	  }
	  
	  public String getTitle()
	  {
	    return this.title;
	  }
	  
	  public void setTitle(String paramString)
	  {
	    this.title = paramString;
	  }
	  
	  public String getContent()
	  {
	    return this.content;
	  }
	  
	  public void setContent(String paramString)
	  {
	    this.content = paramString;
	  }
	  
	  protected String getHour()
	  {
	    if (this.hour.length() < 1)
	      return "00";
	    if ((this.hour.length() > 0) && (this.hour.length() < 2)) {
	      return "0" + this.hour;
	    }
	    return this.hour;
	  }
	  
	  protected void setHour(String paramString)
	  {
	    this.hour = paramString;
	  }
	  
	  protected String getMin()
	  {
	    if (this.min.length() < 1)
	      return "00";
	    if ((this.min.length() > 0) && (this.min.length() < 2)) {
	      return "0" + this.min;
	    }
	    return this.min;
	  }
	  
	  protected void setMin(String paramString)
	  {
	    this.min = paramString;
	  }
	  
	  public long getBuilderId()
	  {
	    return this.builderId;
	  }
	  
	  public void setBuilderId(long paramLong)
	  {
	    this.builderId = paramLong;
	  }
	  
	  protected String getDate()
	  {
	    if (!TextUtils.isEmpty(this.date)) {
			SimpleDateFormat localSimpleDateFormat = new SimpleDateFormat("yyyyMMdd", Locale.ENGLISH);
			try {
	        this.date = this.date.substring(0, 8);
	        
	        long l = Long.parseLong(this.date);
	        localSimpleDateFormat.setLenient(false);
	        localSimpleDateFormat.parse(this.date);
	      } catch (ParseException localParseException) {
	        return localSimpleDateFormat.format(new Date());
	      } catch (Exception localException) {
	        return localSimpleDateFormat.format(new Date());
	      }
	    }
	    return this.date;
	  }
	  
	  protected void setDate(String paramString)
	  {
	    this.date = paramString;
	  }

	public int getPriority() {
		return priority;
	}

	public void setPriority(int priority) {
		this.priority = priority;
	}

	public String getCategory() {
		return category;
	}

	public void setCategory(String category) {
		this.category = category;
	}

	public String getChannelId() {
		return channelId;
	}

	public void setChannelId(String channelId) {
		this.channelId = channelId;
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) return true;
		if (o == null || getClass() != o.getClass()) return false;

		JPushLocalNotification that = (JPushLocalNotification) o;

		return notificationId == that.notificationId;

	}

	@Override
	public int hashCode() {
		return (int) (notificationId ^ (notificationId >>> 32));
	}
}
