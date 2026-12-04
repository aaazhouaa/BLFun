package app.islet.client.data
import org.json.JSONObject
import org.json.JSONArray
import app.islet.client.infra.bili.mapper.s as infraString
import app.islet.client.infra.bili.mapper.l as infraLong
import app.islet.client.infra.bili.mapper.objects as infraObjects

internal fun JSONObject.s(key: String) = infraString(key)
internal fun JSONObject.l(key: String) = infraLong(key)
internal fun JSONArray?.objects() = infraObjects()
