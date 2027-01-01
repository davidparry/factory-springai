package com.davidparry.factory.specmcp.project;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.specmcp.project.Architecture.Declaration;
import com.davidparry.factory.specmcp.project.Architecture.Framework;
import com.davidparry.factory.specmcp.project.Architecture.Language;

import static org.assertj.core.api.Assertions.assertThat;

class ArchitectureTest {

    private static final Architecture ARCHITECTURE = Architecture.load();

    private static final Signatures SIGNATURES = Signatures.load();

    /** One source per language, every declaration in it named, and lines that must not read as one. */
    private static final Map<String, String> SAMPLES = Map.of("kotlin", """
            @Service
            data class Cart(val id: String) {
                suspend fun add(item: Item): Cart = this
                val total = if (items.isEmpty()) 0 else 1
            }

            fun <T> List<T>.second(): T = this[1]
            object Carts
            internal interface Priced
            enum class Size { S, M }
                @Test fun addsAnItem() {
            """, "typescript", """
            export interface Item { price: number }
            export type Id = string;
            export default class Cart {
              private items: Item[] = [];
              add(item: Item): Cart {
                if (item.price > 0) {
                  this.items.push(item);
                }
                return this;
              }
              async total(): Promise<number> {
                for (const item of this.items) {
                }
              }
            }
            export async function load(id: Id): Promise<Cart> {
            }
            export const price = (item: Item): number => item.price;
            const double = async x => x * 2;
            enum Size { S, M }
            """, "javascript", """
            export default class Cart {
              add(item) {
                while (item) {
                }
              }
              static of(items) {
              }
            }
            export function load(id) {
            }
            const total = (cart) => 0;
            let twice = x => x * 2;
            function* ids() {
            }
            """, "python", """
            class Cart:
                def add(self, item):
                    pass

                async def total(self):
                    return 0


            def load(cart_id):
                return Cart()
            """, "go", """
            package cart

            type Cart struct {
            \titems []Item
            }

            func (c *Cart) Add(item Item) *Cart {
            \treturn c
            }

            func Load(id string) (*Cart, error) {
            \treturn nil, nil
            }
            """, "rust", """
            pub struct Cart {
                items: Vec<Item>,
            }

            impl Cart {
                pub fn add(&mut self, item: Item) -> &mut Self {
                    self
                }
            }

            impl<T: Display> fmt::Display for Wrapper<T> {
            }

            pub(crate) enum Size { S, M }
            trait Priced {}
            async fn load() {}
            """, "csharp", """
            namespace Shop;

            [Serializable]
            public sealed class Cart : IEnumerable<Item>
            {
                public Cart(IList<Item> items)
                {
                }

                public async Task<int> TotalAsync(CancellationToken token)
                {
                    if (token.IsCancellationRequested) return 0;
                }

                private static List<Item> Copy<T>(List<Item> items) => items;
            }

            public record struct Money(long Cents);
            internal interface IPriced { }
            """);

    @Test
    void everyLanguageAndFrameworkTheInspectorFindsHasConventionsAndOnlyThoseDo() {
        Set<String> languages = SIGNATURES.ecosystems().stream().flatMap(ecosystem -> ecosystem.languages().stream())
            .collect(Collectors.toSet());
        Set<String> frameworks = SIGNATURES.ecosystems().stream()
            .flatMap(ecosystem -> ecosystem.frameworks().stream().map(Signatures.Framework::id))
            .filter(id -> !id.equals("spring-boot-managed")).collect(Collectors.toSet());

        assertThat(ARCHITECTURE.languages()).extracting(Language::id).doesNotHaveDuplicates()
            .containsExactly("java", "kotlin", "typescript", "javascript", "python", "go", "rust", "csharp");
        assertThat(languages).containsAll(ARCHITECTURE.languages().stream().map(Language::id).toList());
        assertThat(ARCHITECTURE.frameworks()).extracting(Framework::id).doesNotHaveDuplicates()
            .containsExactlyInAnyOrderElementsOf(frameworks);
        ARCHITECTURE.languages().forEach(language -> assertThat(language.conventions()).as(language.id()).isNotEmpty());
        ARCHITECTURE.frameworks().forEach(framework -> assertThat(framework.conventions()).as(framework.id())
            .isNotEmpty());
        assertThat(ARCHITECTURE.language("java").orElseThrow().declarations()).isEmpty();
        assertThat(ARCHITECTURE.language("groovy")).isEmpty();
        assertThat(ARCHITECTURE.framework("spring-boot").orElseThrow().conventions()).first().asString()
            .startsWith("A controller turns a request into calls");
        assertThat(ARCHITECTURE.framework("spring-boot-managed")).isEmpty();
    }

    @Test
    void eachDeclarationPatternCapturesTheNameItDeclares() {
        ARCHITECTURE.languages().stream().filter(language -> !language.id().equals("java")).forEach(language -> {
            assertThat(language.declarations()).as(language.id()).isNotEmpty();
            language.declarations().forEach(declaration -> {
                assertThat(declaration.kind()).as(declaration.pattern()).isIn("type", "constructor", "function");
                assertThat(Pattern.compile(declaration.pattern()).matcher("").groupCount()).as(declaration.pattern())
                    .isEqualTo(1);
            });
        });
        assertThat(declared("kotlin")).containsExactlyInAnyOrder("Cart", "Carts", "Priced", "Size", "add", "second",
                "addsAnItem");
        assertThat(declared("typescript")).containsExactlyInAnyOrder("Item", "Id", "Cart", "Size", "load", "price",
                "double", "add", "total");
        assertThat(declared("javascript")).containsExactlyInAnyOrder("Cart", "load", "ids", "total", "twice", "add",
                "of");
        assertThat(declared("python")).containsExactlyInAnyOrder("Cart", "add", "total", "load");
        assertThat(declared("go")).containsExactlyInAnyOrder("Cart", "Add", "Load");
        assertThat(declared("rust")).containsExactlyInAnyOrder("Cart", "Size", "Priced", "Cart", "Wrapper", "add",
                "load");
        assertThat(declared("csharp")).containsExactlyInAnyOrder("Cart", "Money", "IPriced", "Cart", "TotalAsync",
                "Copy");
    }

    @Test
    void whatTheDataLeavesOutReadsAsEmpty() {
        assertThat(new Architecture(null, null, null).languages()).isEmpty();
        assertThat(new Architecture(null, null, null).frameworks()).isEmpty();
        assertThat(new Architecture(null, null, null).forbidden()).isEmpty();
        assertThat(ARCHITECTURE.forbidden()).isNotEmpty();
        assertThat(new Language("x", null, null).conventions()).isEmpty();
        assertThat(new Language("x", null, null).declarations()).isEmpty();
        assertThat(new Framework("x", null).conventions()).isEmpty();
    }

    private static List<String> declared(String language) {
        List<String> names = new ArrayList<>();
        for (Declaration declaration : ARCHITECTURE.language(language).orElseThrow().declarations()) {
            Matcher matcher = Pattern.compile(declaration.pattern(), Pattern.MULTILINE).matcher(SAMPLES.get(language));
            while (matcher.find()) {
                names.add(matcher.group(1));
            }
        }
        return names;
    }
}
