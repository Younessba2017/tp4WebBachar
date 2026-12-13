package ma.emsi.bachar.tp4webbachar.llm;

import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.parser.apache.tika.ApacheTikaDocumentParser;
import dev.langchain4j.data.document.splitter.DocumentSplitters;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.embedding.onnx.allminilml6v2.AllMiniLmL6V2EmbeddingModel;
import dev.langchain4j.rag.content.retriever.ContentRetriever;
import dev.langchain4j.rag.content.retriever.EmbeddingStoreContentRetriever;
import dev.langchain4j.store.embedding.inmemory.InMemoryEmbeddingStore;
import jakarta.enterprise.context.ApplicationScoped;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

@ApplicationScoped
public class SourcesRag {

    private final EmbeddingModel modele = new AllMiniLmL6V2EmbeddingModel();
    private final ContentRetriever coursRag = charger("rag.pdf");
    private final ContentRetriever coursRoutes = charger("routes.pdf");

    private ContentRetriever charger(String fichier) {
        try (InputStream flux = SourcesRag.class.getResourceAsStream("/" + fichier)) {
            if (flux == null) {
                throw new IllegalStateException("PDF introuvable : " + fichier);
            }

            Document document = new ApacheTikaDocumentParser().parse(flux);
            List<TextSegment> segments = DocumentSplitters.recursive(1000, 100)
                    .split(document);

            var magasin = new InMemoryEmbeddingStore<TextSegment>();
            magasin.addAll(modele.embedAll(segments).content(), segments);

            return EmbeddingStoreContentRetriever.builder()
                    .embeddingStore(magasin)
                    .embeddingModel(modele)
                    .maxResults(2)
                    .minScore(0.5)
                    .build();
        } catch (IOException e) {
            throw new IllegalStateException("Erreur de lecture : " + fichier, e);
        }
    }

    public ContentRetriever getCoursRag() {
        return coursRag;
    }

    public ContentRetriever getCoursRoutes() {
        return coursRoutes;
    }
}