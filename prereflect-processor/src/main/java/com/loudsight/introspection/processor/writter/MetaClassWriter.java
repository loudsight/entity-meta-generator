package com.loudsight.introspection.processor.writter;

import com.loudsight.introspection.processor.exceptions.ClassGenerationException;
import com.loudsight.introspection.processor.MetaInfo;

import javax.annotation.processing.Filer;
import java.io.IOException;

public final class MetaClassWriter extends JavaClassWriter {
    public MetaClassWriter(Filer filer) throws IOException {
        super(filer);
    }

    public void generateMetaClass(MetaInfo metaInfo)
            throws ClassGenerationException {
        this.writeFile(metaInfo);
    }

    public void generateMetaClass(MetaInfo metaInfo, ClassMembers members)
            throws ClassGenerationException {
        this.writeFile(metaInfo, members);
    }

}
