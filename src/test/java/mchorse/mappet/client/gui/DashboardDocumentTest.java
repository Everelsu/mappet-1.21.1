package mchorse.mappet.client.gui;

import net.minecraft.nbt.TagParser;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DashboardDocumentTest {
    @Test
    void changesOnlyFieldsExposedByTheForm() throws Exception {
        var source = TagParser.parseTag("{Extra:1,States:{default:{Name:'Old',Custom:2},guard:{Custom:3}}}");
        var before = TagParser.parseTag("{States:{default:{Name:'Old',Visible:1b}}}");
        var after = TagParser.parseTag("{States:{default:{Name:'New',Visible:1b}}}");

        DashboardDocument.merge(source, before, after);

        assertEquals(TagParser.parseTag("{Extra:1,States:{default:{Name:'New',Custom:2},guard:{Custom:3}}}"), source);
    }
}
