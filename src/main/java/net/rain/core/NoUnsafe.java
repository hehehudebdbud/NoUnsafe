package net.rain.core;

import cpw.mods.modlauncher.serviceapi.ILaunchPluginService;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.*;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;

public class NoUnsafe implements ILaunchPluginService {
    
    
    private static final Set<String> REPORTED_CLASSES = new HashSet<>();
    
    
    private static final Set<String> UNSAFE_CLASS_NAMES = Set.of(
        "sun/misc/Unsafe",
        "jdk/internal/misc/Unsafe",
        "sun.misc.Unsafe",
        "jdk.internal.misc.Unsafe"
    );
    
    @Override
    public String name() {
        return "unsafe_detector_plugin";
    }
    
    @Override
    public EnumSet<Phase> handlesClass(Type classType, boolean isEmpty) {
        
        return EnumSet.of(Phase.BEFORE);
    }
    
    @Override
    public boolean processClass(Phase phase, ClassNode classNode, Type classType) {
        String className = classNode.name;
        
        
        if (REPORTED_CLASSES.contains(className)) {
            return false;
        }
        
        if (className.startsWith("java") || className.startsWith("jdk") || className.startsWith("sun") || className.startsWith("com.sun") || className.startsWith("com/sun") || className.startsWith("net/minecraft") || className.startsWith("org/lwjgl") || className.startsWith("net.minecraft") || className.startsWith("org.lwjgl")) return true;
        
        
        
        if (referencesUnsafe(classNode)) {
            REPORTED_CLASSES.add(className);
            
            
            UnsafeLogger.init();
            UnsafeLogger.logUnsafeDetected(className, Thread.currentThread().getStackTrace());
        }
        
        return false; 
    }
    
    private boolean referencesUnsafe(ClassNode classNode) {
        
        if (classNode.fields != null) {
            for (FieldNode field : classNode.fields) {
                if (isUnsafeType(Type.getType(field.desc))) {
                    UnsafeLogger.log("Unsafe field detected in " + classNode.name + 
                                   ": " + field.name + " (type: " + field.desc + ")");
                    return true;
                }
            }
        }
        
        
        if (classNode.methods != null) {
            for (MethodNode method : classNode.methods) {
                if (method.instructions != null) {
                    for (AbstractInsnNode insn : method.instructions) {
                        if (insn instanceof MethodInsnNode methodInsn) {
                            
                            if (isUnsafeClass(methodInsn.owner)) {
                                UnsafeLogger.log("Unsafe method call detected in " + 
                                    classNode.name + "." + method.name + 
                                    ": " + methodInsn.owner + "." + methodInsn.name);
                                return true;
                            }
                        } else if (insn instanceof FieldInsnNode fieldInsn) {
                            
                            if (isUnsafeClass(fieldInsn.owner)) {
                                UnsafeLogger.log("Unsafe field access detected in " + 
                                    classNode.name + "." + method.name + 
                                    ": " + fieldInsn.owner + "." + fieldInsn.name);
                                return true;
                            }
                        } else if (insn instanceof TypeInsnNode typeInsn) {
                            
                            if (isUnsafeClass(typeInsn.desc)) {
                                UnsafeLogger.log("Unsafe type reference detected in " + 
                                    classNode.name + "." + method.name + 
                                    ": " + typeInsn.desc);
                                return true;
                            }
                        }
                    }
                }
            }
        }
        
        
        if (isUnsafeClass(classNode.superName)) {
            UnsafeLogger.log("Class extends Unsafe class: " + classNode.superName);
            return true;
        }
        
        
        if (classNode.interfaces != null) {
            for (String iface : classNode.interfaces) {
                if (isUnsafeClass(iface)) {
                    UnsafeLogger.log("Class implements Unsafe interface: " + iface);
                    return true;
                }
            }
        }
        
        return false;
    }
    
    private boolean isUnsafeType(Type type) {
        if (type.getSort() == Type.OBJECT) {
            return isUnsafeClass(type.getInternalName());
        }
        return false;
    }
    
    private boolean isUnsafeClass(String internalName) {
        if (internalName == null) return false;
        return UNSAFE_CLASS_NAMES.contains(internalName);
    }
}