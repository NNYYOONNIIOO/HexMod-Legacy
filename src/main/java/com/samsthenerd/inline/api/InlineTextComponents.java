package com.samsthenerd.inline.api;

import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextComponentTranslation;

import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;

/** Transforms literal text without flattening chat component structure or styles. */
public final class InlineTextComponents {
    private InlineTextComponents() {
    }

    /** Returns the original component when none of its text needs changing. */
    public static ITextComponent map(ITextComponent component, UnaryOperator<String> transform) {
        if (component == null) {
            return null;
        }

        ITextComponent result = component;
        if (component instanceof TextComponentString) {
            String text = ((TextComponentString) component).getText();
            String mapped = transform.apply(text);
            if (!text.equals(mapped)) {
                result = new TextComponentString(mapped);
            }
        } else if (component instanceof TextComponentTranslation) {
            TextComponentTranslation translation = (TextComponentTranslation) component;
            Object[] arguments = translation.getFormatArgs();
            Object[] mappedArguments = null;
            for (int index = 0; index < arguments.length; index++) {
                Object argument = arguments[index];
                Object mapped = argument;
                if (argument instanceof ITextComponent) {
                    mapped = map((ITextComponent) argument, transform);
                } else if (argument instanceof String) {
                    String text = (String) argument;
                    String mappedText = transform.apply(text);
                    if (!text.equals(mappedText)) {
                        mapped = mappedText;
                    }
                }
                if (mapped != argument) {
                    if (mappedArguments == null) {
                        mappedArguments = arguments.clone();
                    }
                    mappedArguments[index] = mapped;
                }
            }
            if (mappedArguments != null) {
                // Translation constructors reparent component arguments. Copy
                // unchanged arguments so the original message stays untouched.
                for (int index = 0; index < mappedArguments.length; index++) {
                    if (mappedArguments[index] instanceof ITextComponent
                        && mappedArguments[index] == arguments[index]) {
                        mappedArguments[index] = ((ITextComponent) arguments[index]).createCopy();
                    }
                }
                result = new TextComponentTranslation(translation.getKey(), mappedArguments);
            }
        }

        List<ITextComponent> siblings = component.getSiblings();
        List<ITextComponent> mappedSiblings = null;
        for (int index = 0; index < siblings.size(); index++) {
            ITextComponent sibling = siblings.get(index);
            ITextComponent mapped = map(sibling, transform);
            if (mapped != sibling) {
                if (mappedSiblings == null) {
                    mappedSiblings = new ArrayList<>(siblings);
                }
                mappedSiblings.set(index, mapped);
            }
        }

        if (result == component && mappedSiblings == null) {
            return component;
        }
        if (result == component) {
            result = component.createCopy();
            result.getSiblings().clear();
        }
        result.setStyle(component.getStyle().createShallowCopy());
        for (int index = 0; index < siblings.size(); index++) {
            ITextComponent sibling = mappedSiblings == null
                ? siblings.get(index) : mappedSiblings.get(index);
            // appendSibling also reparents its argument; never attach a node
            // that still belongs to the original message.
            result.appendSibling(sibling == siblings.get(index) ? sibling.createCopy() : sibling);
        }
        return result;
    }
}
