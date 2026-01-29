package Protocolo;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

public class JsonCodec {
  private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();

  public static String toJson(WireMessage msg) {
    return GSON.toJson(msg);
  }

  public static WireMessage fromJson(String json) {
    return GSON.fromJson(json, WireMessage.class);
  }
}

