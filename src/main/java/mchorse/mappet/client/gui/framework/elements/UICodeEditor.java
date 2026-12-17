package mchorse.mappet.client.gui.framework.elements;

import mchorse.mappet.client.gui.framework.UIContext;
import mchorse.mappet.client.gui.framework.UIElement;
import mchorse.mappet.client.gui.framework.UITheme;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

/**
 * Multi-line Mappet/BBS code editor with line numbers gutter, JS/JSON syntax highlighting,
 * vertical scrolling, Tab indentation, and Ctrl+C/V support.
 */
public class UICodeEditor extends UIElement {
    private static final Set<String> KEYWORDS = Set.of(
            "function", "var", "let", "const", "if", "else", "for", "while", "return",
            "true", "false", "null", "undefined", "new", "import", "try", "catch", "switch", "case", "break"
    );
    private static final Set<String> API_WORDS = Set.of("mappet", "global", "c", "Math");
    private static final int LINE_H = 11;
    private static final int GUTTER_W = 30;

    private final List<String> lines = new ArrayList<>();
    private int cursorLine = 0;
    private int cursorCol = 0;
    private int scrollLine = 0;

    public UICodeEditor() {
        this.lines.add("");
    }

    public void setText(String text) {
        this.lines.clear();
        if (text == null || text.isEmpty()) {
            this.lines.add("");
        } else {
            String normalized = text.replace("\r\n", "\n").replace("\r", "\n");
            this.lines.addAll(Arrays.asList(normalized.split("\n", -1)));
        }
        this.cursorLine = 0;
        this.cursorCol = 0;
        this.scrollLine = 0;
    }

    public String getText() {
        return String.join("\n", this.lines);
    }

    @Override
    public boolean mouseClicked(UIContext ctx, double mx, double my, int button) {
        if (!this.isEnabled() || button != 0 || !this.area.isInside(mx, my)) return false;
        ctx.setFocused(this);
        int clickedLine = this.scrollLine + (int) ((my - this.area.y - 4) / LINE_H);
        this.cursorLine = Math.max(0, Math.min(this.lines.size() - 1, clickedLine));
        String line = this.lines.get(this.cursorLine);
        int relX = (int) (mx - (this.area.x + GUTTER_W + 4));
        this.cursorCol = this.findColForX(ctx, line, relX);
        return true;
    }

    private int findColForX(UIContext ctx, String line, int relX) {
        if (relX <= 0) return 0;
        for (int i = 0; i <= line.length(); i++) {
            if (ctx.font.width(line.substring(0, i)) >= relX) return i;
        }
        return line.length();
    }

    @Override
    public boolean mouseScrolled(UIContext ctx, double mx, double my, double scrollX, double scrollY) {
        if (!this.isEnabled() || !this.area.isInside(mx, my)) return false;
        int visibleLines = Math.max(1, (this.area.h - 8) / LINE_H);
        int maxScroll = Math.max(0, this.lines.size() - visibleLines);
        this.scrollLine = Math.max(0, Math.min(maxScroll, this.scrollLine - (int) (scrollY * 3)));
        return true;
    }

    private void ensureCursorVisible() {
        int visibleLines = Math.max(1, (this.area.h - 8) / LINE_H);
        if (this.cursorLine < this.scrollLine) this.scrollLine = this.cursorLine;
        if (this.cursorLine >= this.scrollLine + visibleLines) this.scrollLine = this.cursorLine - visibleLines + 1;
    }

    @Override
    public boolean keyPressed(UIContext ctx, int keyCode, int scanCode, int modifiers) {
        if (ctx.focused != this) return false;
        String cur = this.lines.get(this.cursorLine);
        this.cursorCol = Math.min(this.cursorCol, cur.length());

        if (ctx.isCtrlDown() && keyCode == GLFW.GLFW_KEY_C) {
            ctx.mc.keyboardHandler.setClipboard(this.getText());
            return true;
        }
        if (ctx.isCtrlDown() && keyCode == GLFW.GLFW_KEY_V) {
            String clip = ctx.mc.keyboardHandler.getClipboard();
            if (clip != null && !clip.isEmpty()) {
                this.insertText(clip);
            }
            return true;
        }

        switch (keyCode) {
            case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER -> {
                String before = cur.substring(0, this.cursorCol);
                String after = cur.substring(this.cursorCol);
                this.lines.set(this.cursorLine, before);
                this.lines.add(this.cursorLine + 1, after);
                this.cursorLine++;
                this.cursorCol = 0;
                this.ensureCursorVisible();
                return true;
            }
            case GLFW.GLFW_KEY_TAB -> {
                this.insertText("    ");
                return true;
            }
            case GLFW.GLFW_KEY_BACKSPACE -> {
                if (this.cursorCol > 0) {
                    this.lines.set(this.cursorLine, cur.substring(0, this.cursorCol - 1) + cur.substring(this.cursorCol));
                    this.cursorCol--;
                } else if (this.cursorLine > 0) {
                    String prev = this.lines.get(this.cursorLine - 1);
                    this.cursorCol = prev.length();
                    this.lines.set(this.cursorLine - 1, prev + cur);
                    this.lines.remove(this.cursorLine);
                    this.cursorLine--;
                }
                this.ensureCursorVisible();
                return true;
            }
            case GLFW.GLFW_KEY_DELETE -> {
                if (this.cursorCol < cur.length()) {
                    this.lines.set(this.cursorLine, cur.substring(0, this.cursorCol) + cur.substring(this.cursorCol + 1));
                } else if (this.cursorLine + 1 < this.lines.size()) {
                    this.lines.set(this.cursorLine, cur + this.lines.remove(this.cursorLine + 1));
                }
                return true;
            }
            case GLFW.GLFW_KEY_UP -> {
                if (this.cursorLine > 0) {
                    this.cursorLine--;
                    this.cursorCol = Math.min(this.cursorCol, this.lines.get(this.cursorLine).length());
                    this.ensureCursorVisible();
                }
                return true;
            }
            case GLFW.GLFW_KEY_DOWN -> {
                if (this.cursorLine + 1 < this.lines.size()) {
                    this.cursorLine++;
                    this.cursorCol = Math.min(this.cursorCol, this.lines.get(this.cursorLine).length());
                    this.ensureCursorVisible();
                }
                return true;
            }
            case GLFW.GLFW_KEY_LEFT -> {
                if (this.cursorCol > 0) this.cursorCol--;
                else if (this.cursorLine > 0) {
                    this.cursorLine--;
                    this.cursorCol = this.lines.get(this.cursorLine).length();
                }
                return true;
            }
            case GLFW.GLFW_KEY_RIGHT -> {
                if (this.cursorCol < cur.length()) this.cursorCol++;
                else if (this.cursorLine + 1 < this.lines.size()) {
                    this.cursorLine++;
                    this.cursorCol = 0;
                }
                return true;
            }
            case GLFW.GLFW_KEY_HOME -> { this.cursorCol = 0; return true; }
            case GLFW.GLFW_KEY_END -> { this.cursorCol = cur.length(); return true; }
        }
        return false;
    }

    public void insertText(String text) {
        String normalized = text.replace("\r\n", "\n").replace("\r", "\n");
        String[] parts = normalized.split("\n", -1);
        String cur = this.lines.get(this.cursorLine);
        String before = cur.substring(0, this.cursorCol);
        String after = cur.substring(this.cursorCol);

        if (parts.length == 1) {
            this.lines.set(this.cursorLine, before + parts[0] + after);
            this.cursorCol += parts[0].length();
        } else {
            this.lines.set(this.cursorLine, before + parts[0]);
            for (int i = 1; i < parts.length - 1; i++) {
                this.lines.add(this.cursorLine + i, parts[i]);
            }
            this.cursorLine += parts.length - 1;
            this.lines.add(this.cursorLine, parts[parts.length - 1] + after);
            this.cursorCol = parts[parts.length - 1].length();
        }
        this.ensureCursorVisible();
    }

    @Override
    public boolean charTyped(UIContext ctx, char codePoint, int modifiers) {
        if (ctx.focused != this) return false;
        if (codePoint >= 32 && codePoint != 127) {
            this.insertText(String.valueOf(codePoint));
            return true;
        }
        return false;
    }

    @Override
    protected void renderSelf(UIContext ctx) {
        boolean focused = ctx.focused == this;
        ctx.box(this.area, UITheme.BG_INPUT);
        ctx.box(this.area.x, this.area.y, GUTTER_W, this.area.h, UITheme.BG_HEADER);
        ctx.outline(this.area, focused ? UITheme.BORDER_FOCUS : UITheme.BORDER);

        ctx.graphics.enableScissor(this.area.x + 1, this.area.y + 1, this.area.ex() - 1, this.area.ey() - 1);
        int visibleLines = (this.area.h - 4) / LINE_H + 1;
        for (int i = 0; i < visibleLines; i++) {
            int lineIdx = this.scrollLine + i;
            if (lineIdx >= this.lines.size()) break;
            int y = this.area.y + 4 + i * LINE_H;
            String line = this.lines.get(lineIdx);

            if (focused && lineIdx == this.cursorLine) {
                ctx.box(this.area.x + GUTTER_W, y - 1, this.area.w - GUTTER_W - 1, LINE_H, 0x33FFFFFF);
            }

            // Line number
            String num = String.valueOf(lineIdx + 1);
            ctx.text(num, this.area.x + GUTTER_W - 4 - ctx.font.width(num), y, UITheme.TEXT_MUTED);

            // Syntax-highlighted code line
            this.renderHighlightedLine(ctx, line, this.area.x + GUTTER_W + 4, y);

            // Blinking cursor
            if (focused && lineIdx == this.cursorLine && (System.currentTimeMillis() / 500) % 2 == 0) {
                int col = Math.min(this.cursorCol, line.length());
                int cx = this.area.x + GUTTER_W + 4 + ctx.font.width(line.substring(0, col));
                ctx.box(cx, y - 1, 1, LINE_H, UITheme.ACCENT_BRIGHT);
            }
        }
        ctx.graphics.disableScissor();
    }

    private void renderHighlightedLine(UIContext ctx, String line, int x, int y) {
        int i = 0;
        int len = line.length();
        while (i < len) {
            char ch = line.charAt(i);
            if (ch == '/' && i + 1 < len && line.charAt(i + 1) == '/') {
                String comment = line.substring(i);
                ctx.text(comment, x, y, UITheme.SYN_COMMENT);
                return;
            }
            if (ch == '"' || ch == '\'') {
                int end = i + 1;
                while (end < len && line.charAt(end) != ch) {
                    if (line.charAt(end) == '\\' && end + 1 < len) end++;
                    end++;
                }
                if (end < len) end++;
                String str = line.substring(i, end);
                ctx.text(str, x, y, UITheme.SYN_STRING);
                x += ctx.font.width(str);
                i = end;
                continue;
            }
            if (Character.isDigit(ch)) {
                int end = i;
                while (end < len && (Character.isDigit(line.charAt(end)) || line.charAt(end) == '.')) end++;
                String num = line.substring(i, end);
                ctx.text(num, x, y, UITheme.SYN_NUMBER);
                x += ctx.font.width(num);
                i = end;
                continue;
            }
            if (Character.isLetter(ch) || ch == '_') {
                int end = i;
                while (end < len && (Character.isLetterOrDigit(line.charAt(end)) || line.charAt(end) == '_')) end++;
                String word = line.substring(i, end);
                int color = KEYWORDS.contains(word) ? UITheme.SYN_KEYWORD
                        : (API_WORDS.contains(word) ? UITheme.SYN_API : UITheme.TEXT);
                ctx.text(word, x, y, color);
                x += ctx.font.width(word);
                i = end;
                continue;
            }
            String s = String.valueOf(ch);
            ctx.text(s, x, y, UITheme.TEXT);
            x += ctx.font.width(s);
            i++;
        }
    }
}
