
package ma.emsi.bachar.tp4webbachar.llm;

import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.memory.ChatMemory;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.google.genai.GoogleGenAiChatModel;
import dev.langchain4j.service.AiServices;
import dev.langchain4j.rag.DefaultRetrievalAugmentor;
import dev.langchain4j.rag.query.router.LanguageModelQueryRouter;
import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;

import java.io.Serializable;
import java.util.Map;
import dev.langchain4j.rag.query.transformer.CompressingQueryTransformer;

@Dependent
public class LlmClient implements Serializable {

    public static final String ROLE_COURS = """
        Tu aides l'étudiant à comprendre les cours sur le RAG et la conception des routes.
        Réponds en français en t'appuyant sur les extraits de cours fournis.
        Si les extraits ne permettent pas de répondre, indique-le clairement.
        """;

    @Inject
    private SourcesRag sourcesRag;

    private final ChatModel model;
    private final ChatMemory chatMemory;
    private Assistant assistant;

    public LlmClient() {
        model = GoogleGenAiChatModel.builder()
                .apiKey(System.getenv("GEMINI_KEY"))
                .modelName("gemini-3.5-flash-lite")
                .logRequests(true)
                .logResponses(true)
                .build();

        chatMemory = MessageWindowChatMemory.withMaxMessages(20);
    }

    public void setSystemRole(String systemRole) {
        chatMemory.clear();
        chatMemory.add(SystemMessage.from(systemRole));

        var builder = AiServices.builder(Assistant.class)
                .chatModel(model)
                .chatMemory(chatMemory);

        if (ROLE_COURS.equals(systemRole)) {
            var routeur = LanguageModelQueryRouter.builder()
                    .chatModel(model)
                    .retrieverToDescription(Map.of(
                            sourcesRag.getCoursRag(),
                            "Cours sur le RAG, le fine-tuning et les modèles de langage",
                            sourcesRag.getCoursRoutes(),
                            "Cours de génie civil sur la conception des routes et des chaussées"
                    ))
                    .build();

            var augmentor = DefaultRetrievalAugmentor.builder()
                    .queryTransformer(new CompressingQueryTransformer(model))
                    .queryRouter(routeur)
                    .build();
            builder.retrievalAugmentor(augmentor);
        }

        assistant = builder.build();
    }

    public String envoyerRequete(String question) {
        return this.assistant.chat(question);
    }
}
