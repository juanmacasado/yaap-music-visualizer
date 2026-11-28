// SPDX-License-Identifier: GPL-3.0-only
import javax.tools.*;
import com.sun.source.util.JavacTask;
import java.nio.file.*;
import java.util.*;

/** JDK parser only. This does NOT resolve the missing Xposed API or type-check EntryPoint. */
public final class ParseSources {
    public static void main(String[] args) throws Exception {
        JavaCompiler compiler=ToolProvider.getSystemJavaCompiler();
        DiagnosticCollector<JavaFileObject> diagnostics=new DiagnosticCollector<>();
        try(StandardJavaFileManager files=compiler.getStandardFileManager(diagnostics,null,null)) {
            List<Path> paths;
            try(var walk=Files.walk(Path.of(args[0]))) {paths=walk.filter(p->p.toString().endsWith(".java")).toList();}
            JavacTask task=(JavacTask)compiler.getTask(null,files,diagnostics,List.of("-proc:none","--release","17"),null,files.getJavaFileObjectsFromPaths(paths));
            task.parse();
            for(var d:diagnostics.getDiagnostics())if(d.getKind()==Diagnostic.Kind.ERROR)throw new AssertionError(d.toString());
            System.out.println("PASS: parsed "+paths.size()+" Java source files (syntax only)");
        }
    }
}
