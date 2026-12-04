package app.islet.client.data
import app.islet.client.core.model.settings.AUTO_CDN_ID
import app.islet.client.infra.bili.rewrite as infraRewrite

typealias CdnService = app.islet.client.infra.bili.CdnService
val CdnServices get() = app.islet.client.infra.bili.CdnServices
internal fun isMcdnResource(url: String) = app.islet.client.infra.bili.isMcdnResource(url)

fun cdnServiceById(id: String): CdnService {
    if (id == AUTO_CDN_ID) {
        // 自动模式还没测出结果时先用备用地址，拿到测速结果后再切到最佳节点。
        return app.islet.client.AppGraph.currentAutomaticCdn() ?: CdnServices.first()
    }
    return CdnServices.firstOrNull { it.id == id } ?: CdnServices.first()
}

fun CdnService.rewrite(url: String, backupUrls: List<String> = emptyList()) = infraRewrite(url, backupUrls)
