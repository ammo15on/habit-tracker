package com.example.util

import java.util.Locale
import kotlin.math.roundToInt

enum class WeightageWindow(val label: String, val shortLabel: String, val yearsLabel: String) {
  FIVE_YEAR("Last 5 Years", "5Y", "2020–2024"),
  TEN_YEAR("Last 10 Years", "10Y", "2015–2024"),
  FIFTEEN_YEAR("Last 15 Years", "15Y", "2010–2024")
}

enum class WeightagePriority(val label: String, val badgeHex: Long, val sortRank: Int) {
  HIGH("High Priority", 0xFFDC2626, 3),
  MEDIUM("Medium Priority", 0xFFD97706, 2),
  LOW("Coverage", 0xFF0D9488, 1)
}

enum class WeightageTrend(val label: String, val arrow: String) {
  RISING("Rising", "↑"),
  STEADY("Steady", "→"),
  DECLINING("Slightly Lower", "↓")
}

data class TopicWeightage(
  val topicName: String,
  val sharePct5Y: Int,
  val sharePct10Y: Int,
  val sharePct15Y: Int,
  val tip: String
) {
  fun shareFor(window: WeightageWindow): Int = when (window) {
    WeightageWindow.FIVE_YEAR -> sharePct5Y
    WeightageWindow.TEN_YEAR -> sharePct10Y
    WeightageWindow.FIFTEEN_YEAR -> sharePct15Y
  }
}

data class ChapterWeightage(
  val chapterName: String,
  val subject: String,
  val avgQuestions5Y: Float,
  val avgQuestions10Y: Float,
  val avgQuestions15Y: Float,
  val keywords: List<String>,
  val topics: List<TopicWeightage>
) {
  fun avgQuestions(window: WeightageWindow): Float = when (window) {
    WeightageWindow.FIVE_YEAR -> avgQuestions5Y
    WeightageWindow.TEN_YEAR -> avgQuestions10Y
    WeightageWindow.FIFTEEN_YEAR -> avgQuestions15Y
  }

  fun avgMarks(window: WeightageWindow): Int = (avgQuestions(window) * 4f).roundToInt()

  fun priority(window: WeightageWindow): WeightagePriority {
    val marks = avgMarks(window)
    return when {
      marks >= 10 -> WeightagePriority.HIGH
      marks >= 6 -> WeightagePriority.MEDIUM
      else -> WeightagePriority.LOW
    }
  }

  fun trend(): WeightageTrend {
    val diff = avgQuestions5Y - avgQuestions15Y
    return when {
      diff >= 0.45f -> WeightageTrend.RISING
      diff <= -0.45f -> WeightageTrend.DECLINING
      else -> WeightageTrend.STEADY
    }
  }
}

/**
 * Curated offline NEET historical chapter-wise & topic-wise weightage database
 * across 5-year (2020–2024), 10-year (2015–2024), and 15-year (2010–2024) windows.
 * Average question counts reflect typical per-paper distribution (~4 marks/question).
 */
object NeetWeightageKnowledge {

  private fun t(name: String, p5: Int, p10: Int, p15: Int, tip: String) =
    TopicWeightage(name, p5, p10, p15, tip)

  val ALL_CHAPTERS: List<ChapterWeightage> = listOf(
    // ── PHYSICS ───────────────────────────────────────────────────────────
    ChapterWeightage(
      "Current Electricity", "Physics", 3.4f, 3.1f, 2.8f,
      listOf("current electricity", "ohm", "kirchhoff", "wheatstone", "meter bridge", "potentiometer"),
      listOf(
        t("Kirchhoff's Laws & Circuits", 35, 32, 30, "Drill loop equations & equivalent resistance"),
        t("Cells, EMF & Combinations", 25, 22, 20, "Master series-parallel mixed grouping"),
        t("Drift Velocity, Ohm's Law & Temperature", 25, 24, 24, "Graph-based resistivity shifts"),
        t("Measuring Instruments", 15, 22, 26, "Ammeter/voltmeter conversion & bridge balance")
      )
    ),
    ChapterWeightage(
      "Semiconductor Electronics", "Physics", 3.2f, 2.8f, 2.5f,
      listOf("semiconductor", "diode", "zener", "logic gate", "transistor", "p-n junction"),
      listOf(
        t("Logic Gates & Truth Tables", 42, 38, 34, "Nearly 1 guaranteed question every year"),
        t("p-n Junction, Rectifier & Zener", 38, 36, 34, "Forward/reverse bias curves & voltage regulation"),
        t("Intrinsic/Extrinsic Bands", 20, 18, 16, "Conductivity & band-gap comparisons")
      )
    ),
    ChapterWeightage(
      "Ray Optics and Optical Instruments", "Physics", 2.8f, 2.7f, 2.6f,
      listOf("ray optics", "lens", "mirror", "prism", "microscope", "telescope", "refraction", "tir"),
      listOf(
        t("Lenses, Combinations & Power", 34, 34, 32, "Sign convention + lens maker formula"),
        t("Prism Dispersion & Deviation", 24, 24, 24, "Minimum deviation & thin prism angle"),
        t("TIR & Spherical Mirrors", 22, 22, 24, "Critical angle & magnification ratios"),
        t("Optical Instruments", 20, 20, 20, "Compound microscope & astronomical telescope")
      )
    ),
    ChapterWeightage(
      "Moving Charges and Magnetism", "Physics", 2.6f, 2.4f, 2.3f,
      listOf("moving charges", "magnetism", "biot savart", "ampere", "lorentz", "galvanometer"),
      listOf(
        t("Biot-Savart & Ampere's Law", 36, 34, 32, "Circular loop axis, solenoid & toroid fields"),
        t("Lorentz Force & Circular Path", 34, 34, 36, "Radius, pitch & helical trajectory"),
        t("Torque on Coil & Galvanometer", 30, 32, 32, "Shunt/series conversion calculations")
      )
    ),
    ChapterWeightage(
      "Electrostatic Potential and Capacitance", "Physics", 2.4f, 2.2f, 2.1f,
      listOf("electrostatic potential", "capacitance", "capacitor", "dielectric", "equipotential"),
      listOf(
        t("Capacitor Networks & Dielectrics", 42, 40, 38, "Energy stored, slab insertion & common potential"),
        t("Potential & Equipotential Surfaces", 34, 34, 36, "E = -dV/dr & concentric shell potentials"),
        t("Electric Dipole Potential", 24, 26, 26, "Axial vs equatorial formulas")
      )
    ),
    ChapterWeightage(
      "Electric Charges and Fields", "Physics", 2.2f, 2.1f, 2.0f,
      listOf("electric charges", "coulomb", "gauss", "electric field", "flux"),
      listOf(
        t("Gauss's Law & Flux", 40, 38, 36, "Enclosed charge symmetry tricks"),
        t("Coulomb's Law & Superposition", 35, 36, 38, "Equilibrium of 3 charges & vector balance"),
        t("Dipole Torque & Field", 25, 26, 26, "Stable/unstable equilibrium energy")
      )
    ),
    ChapterWeightage(
      "Dual Nature of Radiation and Matter", "Physics", 2.2f, 2.0f, 1.9f,
      listOf("dual nature", "photoelectric", "de broglie", "einstein", "work function"),
      listOf(
        t("Photoelectric Equation & Graphs", 55, 55, 54, "Stopping potential vs frequency slope"),
        t("de Broglie Wavelength", 45, 45, 46, "λ for accelerated electrons/protons/α particles")
      )
    ),
    ChapterWeightage(
      "Atoms", "Physics", 1.8f, 1.7f, 1.6f,
      listOf("atoms", "bohr", "hydrogen spectrum", "rydberg", "spectral line"),
      listOf(
        t("Bohr Model Radius, Speed & Energy", 52, 50, 50, "Direct Z²/n² proportionality"),
        t("Hydrogen Spectral Series", 48, 50, 50, "Lyman/Balmer/Paschen shortest & longest λ")
      )
    ),
    ChapterWeightage(
      "Nuclei", "Physics", 1.8f, 1.8f, 1.7f,
      listOf("nuclei", "binding energy", "radioactivity", "half life", "fission", "fusion"),
      listOf(
        t("Mass Defect & Binding Energy", 48, 42, 38, "Energy released in fission/fusion reactions"),
        t("Nuclear Size & Density", 30, 26, 24, "R = R₀A^(1/3) & constant density"),
        t("Radioactive Decay Laws", 22, 32, 38, "Half-life & activity fraction drills")
      )
    ),
    ChapterWeightage(
      "System of Particles and Rotational Motion", "Physics", 2.4f, 2.7f, 2.9f,
      listOf("rotational", "torque", "moment of inertia", "angular momentum", "center of mass", "rolling"),
      listOf(
        t("Moment of Inertia Theorems", 38, 36, 34, "Parallel/perpendicular axis standard bodies"),
        t("Angular Momentum & Torque", 34, 34, 34, "Conservation when external torque = 0"),
        t("Rolling Motion & Center of Mass", 28, 30, 32, "Incline acceleration & energy ratio")
      )
    ),
    ChapterWeightage(
      "Thermodynamics", "Physics", 2.2f, 2.3f, 2.4f,
      listOf("thermodynamics", "carnot", "adiabatic", "isothermal", "pv graph", "heat engine"),
      listOf(
        t("First Law & PV Indicator Diagrams", 42, 40, 38, "Cyclic work & sign convention"),
        t("Adiabatic & Polytropic Processes", 34, 32, 30, "TV^(γ-1) & slope comparisons"),
        t("Carnot Engine & Efficiency", 24, 28, 32, "η = 1 - T₂/T₁ ratios")
      )
    ),
    ChapterWeightage(
      "Alternating Current", "Physics", 2.0f, 1.8f, 1.6f,
      listOf("alternating current", "lcr", "resonance", "transformer", "impedance", "rms"),
      listOf(
        t("Series LCR & Resonance", 48, 46, 44, "Impedance, quality factor & phase angle"),
        t("Power Factor & RMS Values", 28, 28, 30, "Average power cos φ calculations"),
        t("Transformers & Losses", 24, 26, 26, "Turn ratio & efficiency numericals")
      )
    ),
    ChapterWeightage(
      "Electromagnetic Induction", "Physics", 1.8f, 1.7f, 1.6f,
      listOf("electromagnetic induction", "emi", "faraday", "lenz", "inductance", "eddy"),
      listOf(
        t("Faraday's Law & Motional EMF", 48, 48, 48, "Bvl & rotating rod across flux"),
        t("Self & Mutual Inductance", 34, 32, 32, "Energy stored ½LI² & solenoid L"),
        t("Lenz's Law Direction", 18, 20, 20, "Conceptual polarity questions")
      )
    ),
    ChapterWeightage(
      "Gravitation", "Physics", 1.8f, 1.7f, 1.6f,
      listOf("gravitation", "escape velocity", "orbital", "kepler", "satellite", "gravity"),
      listOf(
        t("Variation of g (Height/Depth)", 38, 36, 36, "Approximation vs exact formulas"),
        t("Escape & Orbital Velocity", 36, 36, 36, "Satellite energy & binding energy"),
        t("Kepler's Laws & Potential", 26, 28, 28, "T² ∝ R³ ratios")
      )
    ),
    ChapterWeightage(
      "Units and Measurements", "Physics", 2.2f, 1.9f, 1.6f,
      listOf("units", "dimensions", "error", "vernier", "screw gauge", "significant"),
      listOf(
        t("Dimensional Analysis", 42, 40, 42, "Derive & verify physical formulas"),
        t("Error Propagation & Sig Figs", 34, 36, 36, "Percentage error in powers"),
        t("Vernier Calliper & Screw Gauge", 24, 24, 22, "Least count & zero error")
      )
    ),
    ChapterWeightage(
      "Work, Energy and Power", "Physics", 1.8f, 1.8f, 1.9f,
      listOf("work energy", "power", "collision", "spring", "conservative"),
      listOf(
        t("Work-Energy Theorem & Springs", 44, 42, 42, "Variable force integration & ½kx²"),
        t("Elastic/Inelastic Collisions", 32, 34, 34, "Coefficient of restitution e"),
        t("Instantaneous Power & Vertical Circle", 24, 24, 24, "P = F·v & critical speed √(5gR)")
      )
    ),
    ChapterWeightage(
      "Laws of Motion", "Physics", 1.6f, 1.7f, 1.8f,
      listOf("laws of motion", "newton", "friction", "pulley", "banking", "impulse"),
      listOf(
        t("Friction on Inclines & Blocks", 40, 38, 38, "Static vs kinetic threshold"),
        t("Connected Bodies & Pulleys", 34, 36, 36, "Pseudo force & tension FBD"),
        t("Circular Banking & Impulse", 26, 26, 26, "Max safe speed & Δp/Δt")
      )
    ),
    ChapterWeightage(
      "Wave Optics", "Physics", 1.6f, 1.6f, 1.7f,
      listOf("wave optics", "ydse", "interference", "diffraction", "polarization", "brewster"),
      listOf(
        t("YDSE Fringe Width & Intensity", 50, 48, 46, "Maxima/minima ratios & slab shift"),
        t("Single-Slit Diffraction", 28, 28, 28, "Central maxima angular width"),
        t("Polarization & Malus's Law", 22, 24, 26, "Brewster angle tan θp = μ")
      )
    ),
    ChapterWeightage(
      "Oscillations", "Physics", 1.6f, 1.5f, 1.5f,
      listOf("oscillations", "shm", "pendulum", "phase", "spring mass"),
      listOf(
        t("SHM Kinematics & Energy", 50, 48, 48, "v-x ellipse & KE/PE equality point"),
        t("Simple Pendulum & Spring Systems", 30, 32, 32, "Effective g & series/parallel k"),
        t("Phase & Phasor Comparisons", 20, 20, 20, "Time taken between fractional amplitudes")
      )
    ),
    ChapterWeightage(
      "Waves", "Physics", 1.4f, 1.5f, 1.6f,
      listOf("waves", "standing wave", "organ pipe", "beats", "doppler", "harmonics"),
      listOf(
        t("Organ Pipes & Standing Waves", 44, 40, 38, "Open vs closed harmonics & resonance tube"),
        t("Beats & String Tension", 34, 30, 28, "Frequency shift with waxing/filing"),
        t("Doppler Effect", 22, 30, 34, "Check current syllabus focus")
      )
    ),
    ChapterWeightage(
      "Motion in a Straight Line", "Physics", 1.4f, 1.3f, 1.3f,
      listOf("straight line", "kinematics", "1d motion", "relative velocity", "free fall"),
      listOf(
        t("Calculus Kinematics & Graphs", 52, 50, 48, "Area of v-t & a-t curves"),
        t("Free Fall & Uniform Acceleration", 48, 50, 52, "nth second displacement & stopping distance")
      )
    ),
    ChapterWeightage(
      "Motion in a Plane", "Physics", 1.4f, 1.4f, 1.4f,
      listOf("motion in a plane", "projectile", "vectors", "circular motion"),
      listOf(
        t("Projectile Range, Height & Time", 50, 48, 48, "Complementary angle range identity"),
        t("Uniform Circular Motion & Vectors", 50, 52, 52, "Dot/cross product & centripetal accel")
      )
    ),
    ChapterWeightage(
      "Mechanical Properties of Fluids", "Physics", 1.4f, 1.3f, 1.3f,
      listOf("fluids", "bernoulli", "surface tension", "viscosity", "stokes", "pascal", "capillary"),
      listOf(
        t("Surface Tension & Capillarity", 44, 42, 40, "Excess pressure inside drops/bubbles"),
        t("Viscosity & Terminal Velocity", 30, 30, 30, "vT ∝ r² ratios"),
        t("Bernoulli & Continuity", 26, 28, 30, "Efflux velocity & pressure difference")
      )
    ),
    ChapterWeightage(
      "Kinetic Theory", "Physics", 1.4f, 1.3f, 1.2f,
      listOf("kinetic theory", "ktg", "rms speed", "degrees of freedom", "cp cv"),
      listOf(
        t("RMS, Average & Most Probable Speed", 46, 44, 44, "v_rms ∝ √(T/M)"),
        t("Degrees of Freedom & Specific Heat", 36, 36, 36, "Mono/diatomic γ & gas mixtures"),
        t("Mean Free Path", 18, 20, 20, "Direct proportionality to T/P")
      )
    ),
    ChapterWeightage(
      "Thermal Properties of Matter", "Physics", 1.2f, 1.2f, 1.3f,
      listOf("thermal properties", "calorimetry", "conduction", "radiation", "wien", "stefan"),
      listOf(
        t("Radiation Laws (Stefan/Wien)", 40, 38, 38, "λmT = b & cooling rate ratios"),
        t("Calorimetry & Thermal Expansion", 34, 34, 34, "Latent heat mixing & linear α"),
        t("Heat Conduction", 26, 28, 28, "Series/parallel thermal slabs")
      )
    ),
    ChapterWeightage(
      "Electromagnetic Waves", "Physics", 1.4f, 1.2f, 1.0f,
      listOf("electromagnetic waves", "em waves", "displacement current", "spectrum"),
      listOf(
        t("EM Spectrum Order & Uses", 54, 52, 50, "Frequency/wavelength ordering"),
        t("E/B Ratio & Displacement Current", 46, 48, 50, "Direction via E × B = c")
      )
    ),
    ChapterWeightage(
      "Magnetism and Matter", "Physics", 1.0f, 1.0f, 1.1f,
      listOf("magnetism and matter", "dia para ferro", "bar magnet", "susceptibility"),
      listOf(
        t("Dia, Para & Ferromagnetism", 58, 54, 50, "Susceptibility χ & temperature trends"),
        t("Bar Magnet Potential Energy", 42, 46, 50, "Torque & work W = MB(cos θ₁ - cos θ₂)")
      )
    ),
    ChapterWeightage(
      "Mechanical Properties of Solids", "Physics", 1.0f, 0.9f, 0.9f,
      listOf("solids", "youngs modulus", "stress", "strain", "elasticity", "poisson"),
      listOf(
        t("Young's Modulus & Elongation", 60, 58, 58, "ΔL = FL/AY wire ratios"),
        t("Bulk/Shear Modulus & Elastic Energy", 40, 42, 42, "Energy density ½ stress × strain")
      )
    ),

    // ── CHEMISTRY ─────────────────────────────────────────────────────────
    ChapterWeightage(
      "Chemical Bonding and Molecular Structure", "Chemistry", 3.2f, 3.0f, 2.9f,
      listOf("chemical bonding", "vsepr", "hybridization", "mot", "dipole", "bond order", "h-bond"),
      listOf(
        t("MOT & Bond Order", 34, 32, 30, "O₂, N₂, C₂ paramagnetism & bond length"),
        t("VSEPR Shapes & Hybridization", 36, 36, 38, "Lone-pair geometry distortions"),
        t("Dipole Moment & Fajan's Rule", 30, 32, 32, "Covalent character & H-bonding")
      )
    ),
    ChapterWeightage(
      "Coordination Compounds", "Chemistry", 2.8f, 2.5f, 2.3f,
      listOf("coordination", "cft", "vbt", "isomerism", "ligand", "spectrochemical", "cfse"),
      listOf(
        t("CFT, Pairing & Magnetic Moment", 42, 38, 36, "High-spin vs low-spin √(n(n+2))"),
        t("VBT Hybridization & Geometry", 30, 32, 32, "Square planar vs tetrahedral d⁸/d⁹"),
        t("IUPAC & Isomerism", 28, 30, 32, "Geometrical, optical & linkage isomers")
      )
    ),
    ChapterWeightage(
      "Aldehydes, Ketones and Carboxylic Acids", "Chemistry", 2.6f, 2.5f, 2.4f,
      listOf("aldehydes", "ketones", "carboxylic", "aldol", "cannizzaro", "tollens", "fehling"),
      listOf(
        t("Named Reactions (Aldol/Cannizzaro/HVZ)", 42, 40, 38, "Cross-aldol products & Clemmensen/Wolff-Kishner"),
        t("Distinction Tests & Nucleophilic Addition", 34, 34, 36, "Tollens, Fehling, Iodoform, 2,4-DNP"),
        t("Acidic Strength Trends", 24, 26, 26, "Inductive/resonance substituent orders")
      )
    ),
    ChapterWeightage(
      "Equilibrium", "Chemistry", 2.6f, 2.6f, 2.6f,
      listOf("equilibrium", "kp kc", "le chatelier", "ph", "buffer", "ksp", "solubility product"),
      listOf(
        t("pH, Buffers & Salt Hydrolysis", 38, 38, 38, "Henderson equation & common ion effect"),
        t("Solubility Product (Ksp)", 32, 32, 32, "Precipitation threshold comparisons"),
        t("Kp/Kc & Le Chatelier's Principle", 30, 30, 30, "Kp = Kc(RT)^Δng & pressure/temp shifts")
      )
    ),
    ChapterWeightage(
      "Electrochemistry", "Chemistry", 2.4f, 2.2f, 2.1f,
      listOf("electrochemistry", "nernst", "faraday", "conductance", "kohlrausch", "emf"),
      listOf(
        t("Nernst Equation & ΔG°", 38, 36, 34, "Cell potential & log Q calculation"),
        t("Faraday's Laws of Electrolysis", 32, 32, 34, "Mass deposited per coulomb/faraday"),
        t("Molar Conductivity & Kohlrausch", 30, 32, 32, "Strong vs weak electrolyte curves")
      )
    ),
    ChapterWeightage(
      "Chemical Thermodynamics", "Chemistry", 2.4f, 2.3f, 2.2f,
      listOf("chemical thermodynamics", "enthalpy", "entropy", "gibbs", "hess", "spontaneous"),
      listOf(
        t("Gibbs Energy & Spontaneity", 40, 38, 36, "ΔG = ΔH - TΔS sign matrix"),
        t("Work Done & First Law", 32, 32, 32, "Isothermal reversible vs irreversible"),
        t("Hess's Law & Bond Enthalpy", 28, 30, 32, "Enthalpy of formation/combustion")
      )
    ),
    ChapterWeightage(
      "Organic Chemistry: Some Basic Principles", "Chemistry", 2.4f, 2.2f, 2.1f,
      listOf("goc", "basic principles", "resonance", "hyperconjugation", "isomerism", "carbocation", "iupac"),
      listOf(
        t("Electronic Effects (I, R, H)", 42, 40, 38, "Carbocation/carbanion/radical stability"),
        t("IUPAC & Structural Isomerism", 30, 32, 34, "Priority order & functional isomers"),
        t("Purification & Qualitative Analysis", 28, 28, 28, "Kjeldahl, Carius & Lassaigne's test")
      )
    ),
    ChapterWeightage(
      "d and f Block Elements", "Chemistry", 2.2f, 2.0f, 1.9f,
      listOf("d and f", "transition", "lanthanoid", "kmno4", "k2cr2o7", "magnetic"),
      listOf(
        t("Oxidation States, Color & Magnetism", 42, 40, 38, "NCERT d-block table exceptions"),
        t("KMnO₄ & K₂Cr₂O₇ Reactions", 32, 32, 32, "Acidic/basic oxidizing equivalences"),
        t("Lanthanoid Contraction & Actinoids", 26, 28, 30, "Atomic radii & +3/+4 stability")
      )
    ),
    ChapterWeightage(
      "p-Block Elements", "Chemistry", 2.2f, 2.8f, 3.1f,
      listOf("p-block", "group 13", "group 14", "group 15", "group 16", "group 17", "oxoacids", "inert pair"),
      listOf(
        t("Periodic Trends & Inert Pair Effect", 40, 34, 30, "Oxidizing/reducing hydride orders"),
        t("Oxoacids & Structures", 35, 36, 38, "Phosphorus/sulfur/halogen bond counts"),
        t("Interhalogen & Noble Gas Compounds", 25, 30, 32, "XeF₂, XeF₄, XeF₆ geometries")
      )
    ),
    ChapterWeightage(
      "Chemical Kinetics", "Chemistry", 2.0f, 1.9f, 1.8f,
      listOf("chemical kinetics", "first order", "half life", "arrhenius", "activation energy", "rate law"),
      listOf(
        t("First-Order Rate & Half-Life", 48, 46, 44, "t_99.9 / t_50 ratios & log graphs"),
        t("Order, Molecularity & Rate Law", 28, 28, 30, "Unit of rate constant k"),
        t("Arrhenius Equation & Catalysis", 24, 26, 26, "Activation energy slope -Ea/2.303R")
      )
    ),
    ChapterWeightage(
      "Solutions", "Chemistry", 2.0f, 1.9f, 1.9f,
      listOf("solutions", "raoult", "colligative", "osmotic", "vant hoff", "elevation", "depression"),
      listOf(
        t("Colligative Properties & van 't Hoff", 48, 46, 44, "i·m freezing/boiling/osmotic comparisons"),
        t("Raoult's Law & Azeotropes", 34, 34, 36, "Positive vs negative deviation examples"),
        t("Concentration Terms & Henry's Law", 18, 20, 20, "Molarity/molality conversions")
      )
    ),
    ChapterWeightage(
      "Hydrocarbons", "Chemistry", 2.0f, 2.0f, 2.0f,
      listOf("hydrocarbons", "alkane", "alkene", "alkyne", "benzene", "ozonolysis", "markovnikov"),
      listOf(
        t("Alkenes — Markovnikov & Ozonolysis", 40, 38, 38, "Rearrangement in HBr/H₂O addition"),
        t("Aromatic EAS & Directing Groups", 34, 34, 34, "Friedel-Crafts, nitration, halogenation"),
        t("Alkynes & Conformations", 26, 28, 28, "Terminal alkyne acidity & Newman projections")
      )
    ),
    ChapterWeightage(
      "Alcohols, Phenols and Ethers", "Chemistry", 1.8f, 1.8f, 1.8f,
      listOf("alcohols", "phenols", "ethers", "reimer tiemann", "kolbe", "williamson", "lucas"),
      listOf(
        t("Phenol Reactions (Reimer-Tiemann/Kolbe)", 38, 36, 36, "Electrophilic substitution & acidity"),
        t("Alcohol Dehydration & Lucas Test", 34, 34, 34, "1°/2°/3° reactivity & PCC vs KMnO₄"),
        t("Williamson Synthesis & HI Cleavage", 28, 30, 30, "SN1 vs SN2 ether cleavage cases")
      )
    ),
    ChapterWeightage(
      "Amines", "Chemistry", 1.8f, 1.6f, 1.5f,
      listOf("amines", "hinsberg", "diazonium", "gabriel", "carbylamine", "basicity"),
      listOf(
        t("Basicity Order (Gas vs Aqueous)", 40, 38, 36, "2° > 1° > 3° methyl vs 2° > 3° > 1° ethyl"),
        t("Distinction Tests & Named Reactions", 36, 36, 36, "Hinsberg, Carbylamine, Hoffmann Bromamide"),
        t("Diazonium Salt Coupling & Sandmeyer", 24, 26, 28, "Convert aryl amine to halide/phenol")
      )
    ),
    ChapterWeightage(
      "Structure of Atom", "Chemistry", 1.8f, 1.7f, 1.7f,
      listOf("structure of atom", "quantum numbers", "orbital", "nodes", "bohr", "heisenberg"),
      listOf(
        t("Quantum Numbers & Nodes", 48, 46, 44, "Radial/angular nodes & Pauli/Hund rules"),
        t("Bohr, Rydberg & Photoelectric", 32, 34, 36, "Overlap with Physics modern concepts"),
        t("Electronic Configuration Exceptions", 20, 20, 20, "Cr, Cu, half-filled stability")
      )
    ),
    ChapterWeightage(
      "Haloalkanes and Haloarenes", "Chemistry", 1.6f, 1.5f, 1.5f,
      listOf("haloalkanes", "haloarenes", "sn1", "sn2", "elimination", "saytzeff", "grignard"),
      listOf(
        t("SN1 vs SN2 Reactivity & Stereochemistry", 50, 48, 46, "Racemization vs inversion orders"),
        t("Elimination (E2/Saytzeff) & Aryl Halides", 30, 32, 32, "Resonance inertia in chlorobenzene"),
        t("Polyhalogen & Named Conversions", 20, 20, 22, "Finkelstein, Swarts, Wurtz-Fittig")
      )
    ),
    ChapterWeightage(
      "Classification of Elements and Periodicity", "Chemistry", 1.6f, 1.4f, 1.3f,
      listOf("periodicity", "ionization", "electron gain", "electronegativity", "atomic radius"),
      listOf(
        t("IE & Electron Gain Exceptions", 52, 50, 48, "Be>B, N>O, Cl>F, diagonal relationship"),
        t("Ionic Radii & Oxide Nature", 48, 50, 52, "Isoelectronic species & acidic/basic oxides")
      )
    ),
    ChapterWeightage(
      "Some Basic Concepts of Chemistry", "Chemistry", 1.6f, 1.4f, 1.3f,
      listOf("basic concepts", "mole", "stoichiometry", "limiting reagent", "empirical", "molarity"),
      listOf(
        t("Stoichiometry & Limiting Reagent", 52, 50, 50, "Fast mole-ratio shortcuts"),
        t("Empirical Formula & Concentration", 48, 50, 50, "Mass %, ppm, molality/molarity")
      )
    ),
    ChapterWeightage(
      "Biomolecules (Chemistry)", "Chemistry", 1.4f, 1.3f, 1.2f,
      listOf("biomolecules (chemistry)", "glucose", "amino acid", "zwitterion", "vitamin", "nucleic"),
      listOf(
        t("Carbohydrates & Anomers", 46, 44, 44, "Reducing vs non-reducing sugars & linkages"),
        t("Proteins, Vitamins & Nucleic Bases", 54, 56, 56, "Deficiency table & DNA/RNA bases")
      )
    ),
    ChapterWeightage(
      "Redox Reactions", "Chemistry", 1.2f, 1.1f, 1.1f,
      listOf("redox", "oxidation number", "disproportionation", "balancing", "equivalent"),
      listOf(
        t("Oxidation Number & Disproportionation", 56, 54, 52, "CrO₅, H₂SO₅, S₄O₆²⁻ exceptions"),
        t("Balancing & Equivalent Weight", 44, 46, 48, "n-factor in acidic/basic titration")
      )
    ),

    // ── BOTANY ────────────────────────────────────────────────────────────
    ChapterWeightage(
      "Molecular Basis of Inheritance", "Botany", 4.6f, 4.2f, 3.8f,
      listOf("molecular basis", "dna", "replication", "transcription", "translation", "lac operon", "genetic code"),
      listOf(
        t("DNA Replication, Meselson & Enzymes", 26, 26, 26, "Verbatim NCERT enzyme roles"),
        t("Transcription & Genetic Code", 28, 28, 28, "Degeneracy, splicing & polarity"),
        t("Lac Operon & Translation", 24, 24, 24, "Inducer vs repressor logic"),
        t("Human Genome Project & Fingerprinting", 22, 22, 22, "VNTR/satellite DNA & BAC/YAC")
      )
    ),
    ChapterWeightage(
      "Principles of Inheritance and Variation", "Botany", 4.2f, 4.0f, 3.8f,
      listOf("inheritance", "mendel", "linkage", "pedigree", "hemophilia", "aneuploidy", "blood group"),
      listOf(
        t("Mendelian Crosses & Exceptions", 32, 32, 32, "Codominance, incomplete & polygenic"),
        t("Pedigree & Genetic Disorders", 32, 32, 30, "Down, Klinefelter, Turner, sickle-cell"),
        t("Linkage, Recombination & Sex Determination", 36, 36, 38, "Drosophila map distance & XO/XY/ZW")
      )
    ),
    ChapterWeightage(
      "Cell Cycle and Cell Division", "Botany", 3.8f, 3.2f, 2.7f,
      listOf(
        "cell cycle", "mitosis", "meiosis", "prophase", "metaphase", "anaphase", "telophase",
        "pachytene", "zygotene", "leptotene", "diplotene", "diakinesis", "crossing over",
        "chiasmata", "synapsis", "bivalent", "tetrad", "interphase", "cytokinesis",
        "quiescent stage", "g1 phase", "g2 phase", "s phase", "g0 phase", "spindle fibre"
      ),
      listOf(
        t("Meiosis I Prophase Substages", 50, 48, 46, "L-Z-P-D-D sequence & chiasmata"),
        t("Interphase (G1/S/G2/G0) & DNA Amount", 32, 32, 32, "2C→4C chromosome count traps"),
        t("Mitosis Stages & Significance", 18, 20, 22, "Metaphase plate & anaphase split")
      )
    ),
    ChapterWeightage(
      "Sexual Reproduction in Flowering Plants", "Botany", 3.4f, 3.2f, 3.0f,
      listOf("flowering plants", "pollination", "embryo sac", "endosperm", "apomixis", "double fertilization"),
      listOf(
        t("Pollen, Ovule & Embryo Sac", 34, 34, 34, "7-celled 8-nucleate diagram"),
        t("Pollination Agents & Outbreeding", 34, 34, 34, "Geitonogamy vs xenogamy table"),
        t("Double Fertilization, Seed & Apomixis", 32, 32, 32, "Perisperm, scutellum & polyembryony")
      )
    ),
    ChapterWeightage(
      "Morphology of Flowering Plants", "Botany", 3.2f, 3.1f, 3.0f,
      listOf("morphology", "aestivation", "placentation", "floral formula", "fabaceae", "solanaceae", "liliaceae"),
      listOf(
        t("Floral Families & Formulas", 38, 36, 34, "Memorize family examples line-by-line"),
        t("Placentation, Aestivation & Symmetry", 36, 36, 36, "Match-the-column high yield"),
        t("Root/Stem/Leaf Modifications & Fruit", 26, 28, 30, "Drupe, parthenocarpic & phyllotaxy")
      )
    ),
    ChapterWeightage(
      "Cell: The Unit of Life", "Botany", 3.2f, 2.9f, 2.7f,
      listOf(
        "unit of life", "cell theory", "omnis cellula", "rudolf virchow", "organelle",
        "endomembrane", "prokaryotic", "eukaryotic", "mesosome", "glycocalyx", "fimbriae",
        "inclusion bodies", "gas vacuole", "pplo", "mycoplasma", "polysome", "chromatophore",
        "golgi", "lysosome", "hydrolytic enzyme", "vacuole", "tonoplast", "endoplasmic reticulum",
        "rough er", "smooth er", "mitochondria", "chloroplast", "plastid", "leucoplast",
        "thylakoid", "grana", "stroma", "cristae", "ribosome", "cytoskeleton", "microtubule",
        "microfilament", "centrosome", "centriole", "axoneme", "cartwheel", "nucleolus",
        "nuclear envelope", "nuclear pore", "metacentric", "sub-metacentric", "acrocentric",
        "telocentric", "centromere", "chromatin", "balbiani", "microbodies", "cell wall"
      ),
      listOf(
        t("Endomembrane System & Plastids", 38, 36, 36, "Golgi, ER, lysosomes & vacuoles"),
        t("Prokaryote vs Eukaryote Structures", 32, 32, 32, "Mesosome, pili, 70S/80S, flagella 9+2"),
        t("Nucleus & Chromosome Types", 30, 32, 32, "Meta/submeta/acro/telocentric")
      )
    ),
    ChapterWeightage(
      "Plant Kingdom", "Botany", 3.0f, 3.0f, 3.0f,
      listOf("plant kingdom", "algae", "bryophytes", "pteridophytes", "gymnosperms", "haplo diplontic"),
      listOf(
        t("Algae Classes Table", 40, 38, 36, "Pigments, stored food, cell wall & flagella"),
        t("Bryophytes & Pteridophytes", 34, 34, 34, "Heterospory, Selaginella, Sphagnum"),
        t("Gymnosperms & Life Cycles", 26, 28, 30, "Haplontic/diplontic/haplo-diplontic")
      )
    ),
    ChapterWeightage(
      "Photosynthesis in Higher Plants", "Botany", 3.0f, 2.6f, 2.3f,
      listOf("photosynthesis", "calvin", "c3", "c4", "photorespiration", "chemiosmotic", "z scheme"),
      listOf(
        t("C3 vs C4 Pathway & Photorespiration", 40, 38, 36, "RuBisCO, Kranz anatomy & ATP cost"),
        t("Light Reaction & Chemiosmosis", 38, 38, 38, "Cyclic vs non-cyclic PS-I/PS-II"),
        t("Pigments & Limiting Factors", 22, 24, 26, "Blackman's law & action spectrum")
      )
    ),
    ChapterWeightage(
      "Anatomy of Flowering Plants", "Botany", 2.8f, 2.7f, 2.6f,
      listOf("anatomy", "vascular bundle", "xylem", "phloem", "stomata", "monocot", "dicot"),
      listOf(
        t("Tissue Systems & Vascular Bundles", 42, 38, 36, "Conjoint/radial/open/closed"),
        t("Dicot vs Monocot Root/Stem/Leaf", 36, 36, 36, "Bulliform cells, Casparian strips"),
        t("Secondary Growth (Wood/Cork)", 22, 26, 28, "Spring vs autumn wood & lenticels")
      )
    ),
    ChapterWeightage(
      "Biological Classification", "Botany", 2.8f, 3.0f, 3.1f,
      listOf("biological classification", "monera", "protista", "fungi", "virus", "viroid", "lichen"),
      listOf(
        t("Fungi Classes & Spores", 38, 38, 38, "Phyco/Asco/Basidio/Deuteromycetes examples"),
        t("Monera & Protista", 34, 34, 34, "Archaebacteria, diatoms, dinoflagellates"),
        t("Viruses, Viroids, Prions & Lichens", 28, 28, 28, "Scientists + disease match table")
      )
    ),
    ChapterWeightage(
      "Respiration in Plants", "Botany", 2.4f, 2.1f, 1.9f,
      listOf("respiration in plants", "glycolysis", "krebs", "ets", "rq", "fermentation"),
      listOf(
        t("Glycolysis, Krebs Cycle & ATP Yield", 42, 40, 40, "Substrate-level vs oxidative ATP"),
        t("Electron Transport System (ETS)", 34, 34, 34, "Complex I–V & cytochrome order"),
        t("RQ Values & Amphibolic Pathway", 24, 26, 26, "Carbohydrate/fat/protein RQ table")
      )
    ),
    ChapterWeightage(
      "Plant Growth and Development", "Botany", 2.6f, 2.2f, 1.9f,
      listOf("plant growth", "auxin", "gibberellin", "cytokinin", "ethylene", "aba", "plasticity"),
      listOf(
        t("Plant Growth Regulators (PGRs)", 68, 64, 60, "Nearly 2 direct example Qs per year"),
        t("Growth Curves & Plasticity", 32, 30, 28, "Sigmoid vs arithmetic, heterophylly")
      )
    ),
    ChapterWeightage(
      "Biodiversity and Conservation", "Botany", 2.4f, 2.2f, 2.0f,
      listOf("biodiversity", "in situ", "ex situ", "hotspot", "evil quartet", "species area"),
      listOf(
        t("Loss Causes & Species-Area Relationship", 44, 42, 40, "Z value & Rivet popper hypothesis"),
        t("In-situ vs Ex-situ Conservation", 40, 40, 42, "Sacred groves, hotspots, cryo"),
        t("Earth Summit & Extinction Examples", 16, 18, 18, "Dodo, Quagga, Thylacine dates")
      )
    ),
    ChapterWeightage(
      "Ecosystem", "Botany", 2.2f, 2.2f, 2.1f,
      listOf("ecosystem", "productivity", "decomposition", "pyramid", "energy flow", "trophic"),
      listOf(
        t("Decomposition Steps & Productivity", 42, 40, 38, "GPP - R = NPP & lignin/nitrogen rate"),
        t("Ecological Pyramids & 10% Law", 42, 40, 38, "Inverted biomass pyramid in sea"),
        t("Nutrient Cycling & Succession", 16, 20, 24, "Historical baseline comparison")
      )
    ),
    ChapterWeightage(
      "Organisms and Populations", "Botany", 2.2f, 2.2f, 2.1f,
      listOf("organisms and populations", "interaction", "mutualism", "commensalism", "logistic", "age pyramid"),
      listOf(
        t("Population Interactions Table", 50, 48, 46, "Match (+/−/0) with exact NCERT examples"),
        t("Growth Models & Verhulst-Pearl", 34, 34, 34, "Exponential vs logistic carrying capacity K"),
        t("Age Pyramids & Adaptations", 16, 18, 20, "Expanding/stable/declining shapes")
      )
    ),
    ChapterWeightage(
      "Microbes in Human Welfare", "Botany", 2.0f, 1.9f, 1.8f,
      listOf("microbes", "sewage", "biogas", "biofertilizer", "biocontrol", "statins", "cyclosporin"),
      listOf(
        t("Industrial Chemicals & Bioactive Molecules", 48, 46, 44, "Cyclosporin A, Statin, Streptokinase"),
        t("Sewage Treatment (BOD) & Biogas", 28, 30, 30, "Flocs & activated sludge sequence"),
        t("Biocontrol & Biofertilizers", 24, 24, 26, "Trichoderma, Baculovirus, Mycorrhiza")
      )
    ),
    ChapterWeightage(
      "The Living World", "Botany", 1.2f, 1.3f, 1.3f,
      listOf("living world", "binomial", "taxonomy", "taxon", "hierarchy", "nomenclature"),
      listOf(
        t("Taxonomic Hierarchy & Table", 58, 54, 52, "Man, Housefly, Mango, Wheat table"),
        t("Binomial Nomenclature Rules", 42, 46, 48, "ICBN/ICZN italics & author citation")
      )
    ),

    // ── ZOOLOGY ───────────────────────────────────────────────────────────
    ChapterWeightage(
      "Biotechnology: Principles and Processes", "Zoology", 4.4f, 3.8f, 3.3f,
      listOf("biotechnology: principles", "pcr", "plasmid", "pbr322", "restriction", "gel electrophoresis", "bioreactor"),
      listOf(
        t("Restriction Enzymes & Gel Electrophoresis", 34, 32, 30, "EcoRI palindromes, ethidium bromide"),
        t("Vectors (pBR322) & Selectable Markers", 34, 34, 34, "Insertional inactivation, blue-white"),
        t("PCR, Downstream & Bioreactors", 32, 34, 36, "Taq polymerase steps & stirred tank")
      )
    ),
    ChapterWeightage(
      "Biomolecules", "Zoology", 4.0f, 3.5f, 3.1f,
      listOf("biomolecules", "enzyme", "amino acid", "protein", "inhibitor", "coenzyme", "secondary metabolite"),
      listOf(
        t("Enzymes, Inhibition & Cofactors", 42, 40, 38, "Competitive vs Km/Vmax curves"),
        t("Metabolites, Amino Acids & Lipids", 32, 32, 32, "NCERT primary/secondary table"),
        t("Protein Structure & Polysaccharides", 26, 28, 30, "α-helix, β-pleated, inulin, chitin")
      )
    ),
    ChapterWeightage(
      "Animal Kingdom", "Zoology", 3.6f, 3.4f, 3.3f,
      listOf("animal kingdom", "phylum", "coelom", "chordata", "arthropoda", "mollusca", "cyclostomata"),
      listOf(
        t("Basis of Classification & Non-Chordates", 52, 50, 50, "Match phylum traits + examples"),
        t("Chordata, Vertebrata & Classes", 48, 50, 50, "Chondrichthyes vs Osteichthyes, Aves")
      )
    ),
    ChapterWeightage(
      "Biotechnology and its Applications", "Zoology", 3.4f, 2.8f, 2.4f,
      listOf("biotechnology and its applications", "bt cotton", "rnai", "gene therapy", "ada", "insulin", "transgenic"),
      listOf(
        t("Bt Cotton & RNA Interference", 38, 36, 34, "cryIAc/cryIIAb/cryIAb & Meloidegyne"),
        t("Genetically Engineered Insulin & ADA", 38, 36, 34, "Pro-insulin C-peptide & SCID therapy"),
        t("Molecular Diagnosis & Biopiracy", 24, 28, 32, "ELISA, PCR early detection & GEAC")
      )
    ),
    ChapterWeightage(
      "Human Reproduction", "Zoology", 3.2f, 3.1f, 3.0f,
      listOf("human reproduction", "spermatogenesis", "oogenesis", "menstrual cycle", "placenta", "hormone"),
      listOf(
        t("Gametogenesis & Hormonal Axis", 38, 36, 36, "LH/FSH surge, polar bodies, ploidy"),
        t("Menstrual Cycle Diagram", 34, 34, 34, "Proliferative vs luteal peaks"),
        t("Implantation, Placenta & Parturition", 28, 30, 30, "hCG/hPL/relaxin & fetal ejection")
      )
    ),
    ChapterWeightage(
      "Structural Organisation in Animals", "Zoology", 3.2f, 2.9f, 2.7f,
      listOf("structural organisation", "epithelium", "connective", "cockroach", "frog", "junction"),
      listOf(
        t("Epithelial, Connective & Junctions", 48, 44, 42, "Tight/adhering/gap & ciliated locations"),
        t("Cockroach & Frog Systems", 52, 56, 58, "Digestive, circulatory & reproductive tracts")
      )
    ),
    ChapterWeightage(
      "Human Health and Disease", "Zoology", 3.0f, 3.0f, 3.0f,
      listOf("human health", "immunity", "antibody", "malaria", "aids", "cancer", "drugs", "opioid"),
      listOf(
        t("Immunity, Antibodies & Vaccines", 38, 36, 36, "IgA/IgE/IgG/IgM & active vs passive"),
        t("Infectious Diseases & Plasmodium", 34, 34, 34, "Causal agent + diagnostic test"),
        t("AIDS, Cancer & Drugs of Abuse", 28, 30, 30, "Morphine/cannabinoids/cocaine sources")
      )
    ),
    ChapterWeightage(
      "Locomotion and Movement", "Zoology", 2.8f, 2.4f, 2.1f,
      listOf("locomotion", "sarcomere", "muscle contraction", "joints", "axial skeleton", "actin", "myosin"),
      listOf(
        t("Sarcomere & Sliding Filament", 42, 40, 38, "A/I/H/Z zones during contraction"),
        t("Joints & Skeletal Disorders", 36, 36, 36, "Ball-socket, pivot, gout, myasthenia"),
        t("Ribs, Vertebrae & Limb Bones", 22, 24, 26, "Floating/false ribs & acetabulum")
      )
    ),
    ChapterWeightage(
      "Body Fluids and Circulation", "Zoology", 2.6f, 2.3f, 2.1f,
      listOf("body fluids", "ecg", "cardiac cycle", "blood group", "coagulation", "leucocyte"),
      listOf(
        t("ECG Waves & Cardiac Cycle", 40, 38, 36, "P/QRS/T + joint diastole 0.8s"),
        t("WBCs, Blood Groups & Clotting", 38, 38, 38, "Erythroblastosis fetalis & fibrin"),
        t("Cardiac Output & Regulation", 22, 24, 26, "SV × HR & nodal conduction")
      )
    ),
    ChapterWeightage(
      "Reproductive Health", "Zoology", 2.6f, 2.4f, 2.2f,
      listOf("reproductive health", "contraceptive", "iud", "ivf", "zift", "gift", "sti"),
      listOf(
        t("Contraceptive Methods Table", 48, 46, 44, "Cu-T, LNG-20, Lippes loop, pills"),
        t("ART (IVF/ZIFT/GIFT/ICSI)", 34, 34, 34, "Exact site of embryo/gamete transfer"),
        t("STIs & MTP Regulations", 18, 20, 22, "Non-curable viral STIs")
      )
    ),
    ChapterWeightage(
      "Chemical Coordination and Integration", "Zoology", 2.4f, 2.2f, 2.1f,
      listOf("chemical coordination", "endocrine", "pituitary", "thyroid", "adrenal", "insulin", "hormone"),
      listOf(
        t("Pituitary, Thyroid & Adrenal Disorders", 44, 42, 40, "Addison's, Graves', acromegaly"),
        t("Mechanism of Hormone Action", 32, 32, 32, "Secondary messengers vs intracellular"),
        t("GI, Heart & Kidney Hormones", 24, 26, 28, "ANF, EPO, CCK, GIP, gastrin")
      )
    ),
    ChapterWeightage(
      "Neural Control and Coordination", "Zoology", 2.4f, 2.2f, 2.1f,
      listOf("neural control", "neuron", "action potential", "synapse", "brain", "limbic"),
      listOf(
        t("Conduction & Synaptic Transmission", 44, 42, 40, "Depolarization, Na⁺/K⁺ pump"),
        t("Brain Regions & Functions", 38, 38, 38, "Hypothalamus, limbic, medulla, pons"),
        t("Eye/Ear Legacy Concepts", 18, 20, 22, "Check latest syllabus inclusion")
      )
    ),
    ChapterWeightage(
      "Breathing and Exchange of Gases", "Zoology", 2.4f, 2.1f, 2.0f,
      listOf("breathing", "lung volume", "spirometry", "dissociation curve", "hemoglobin", "co2 transport"),
      listOf(
        t("Respiratory Volumes & Capacities", 42, 40, 38, "VC, FRC, IC, EC numerical additions"),
        t("O₂ Dissociation Curve & Shifts", 36, 36, 36, "Right shift conditions (Bohr)"),
        t("Transport of CO₂ & Disorders", 22, 24, 26, "Bicarbonate shift & emphysema")
      )
    ),
    ChapterWeightage(
      "Excretory Products and their Elimination", "Zoology", 2.2f, 2.1f, 2.0f,
      listOf("excretory", "nephron", "gfr", "raas", "adh", "counter current", "anf"),
      listOf(
        t("RAAS, ADH & ANF Regulation", 40, 38, 36, "Vasoconstriction vs vasodilation"),
        t("Counter-Current & Nephron Segments", 38, 38, 38, "PCT/DCT/Henle loop permeability"),
        t("Nitrogenous Wastes & Disorders", 22, 24, 26, "Ureotelic/uricotelic & renal calculi")
      )
    ),
    ChapterWeightage(
      "Evolution", "Zoology", 2.2f, 2.3f, 2.4f,
      listOf("evolution", "hardy weinberg", "adaptive radiation", "homologous", "analogous", "human evolution"),
      listOf(
        t("Hardy-Weinberg Equilibrium", 38, 36, 34, "p² + 2pq + q² = 1 calculations"),
        t("Homology, Analogy & Adaptive Radiation", 36, 36, 36, "Marsupials, Darwin finches, examples"),
        t("Origin of Life & Human Ancestors", 26, 28, 30, "Miller experiment + cranial capacities")
      )
    )
  )

  fun matchChapter(chapterName: String, subject: String? = null): ChapterWeightage? {
    val norm = chapterName.trim().lowercase(Locale.ROOT)
    if (norm.isBlank()) return null

    val pool = if (!subject.isNullOrBlank()) {
      ALL_CHAPTERS.filter { it.subject.equals(subject, ignoreCase = true) }.ifEmpty { ALL_CHAPTERS }
    } else ALL_CHAPTERS

    // 1. Exact match
    pool.firstOrNull { it.chapterName.equals(chapterName.trim(), ignoreCase = true) }?.let { return it }

    // 2. Full chapter name present inside input text (longest exact name wins)
    pool.filter { norm.contains(it.chapterName.lowercase(Locale.ROOT)) }
      .maxByOrNull { it.chapterName.length }
      ?.let { return it }

    // 3. Weighted keyword scoring (word-boundary safe; multi-word phrases score higher)
    val bestKeyword = pool
      .map { ch ->
        var score = 0
        for (kw in ch.keywords) {
          val kwRegex = Regex("""(?<![a-z0-9])${Regex.escape(kw)}(?![a-z0-9])""")
          if (kwRegex.containsMatchIn(norm)) {
            score += if (' ' in kw) 4 else 2
          }
        }
        ch to score
      }
      .filter { it.second > 0 }
      .maxByOrNull { it.second }
      ?.first
    if (bestKeyword != null) return bestKeyword

    // 4. Short input containment fallback (only when input looks like a chapter title <= 50 chars)
    if (norm.length in 5..50) {
      pool.filter { it.chapterName.lowercase(Locale.ROOT).contains(norm) }
        .maxByOrNull { norm.length.toFloat() / it.chapterName.length.coerceAtLeast(1) }
        ?.let { return it }
    }

    // 5. Token overlap fallback
    val tokens = norm.split(Regex("[^a-z0-9]+")).filter { it.length >= 4 && it != "chapter" && it != "unit" }
    if (tokens.isEmpty()) return null
    return pool
      .map { ch ->
        val cNorm = ch.chapterName.lowercase(Locale.ROOT)
        val overlap = tokens.count { cNorm.contains(it) }
        ch to overlap
      }
      .filter { it.second > 0 }
      .maxByOrNull { it.second }
      ?.first
  }

  fun forSubject(subject: String, window: WeightageWindow): List<ChapterWeightage> {
    val list = if (subject.equals("All", ignoreCase = true)) {
      ALL_CHAPTERS
    } else {
      ALL_CHAPTERS.filter { it.subject.equals(subject, ignoreCase = true) }
    }
    return list.sortedByDescending { it.avgQuestions(window) }
  }

  fun totalEstimatedMarks(subject: String, window: WeightageWindow): Int {
    return forSubject(subject, window).sumOf { it.avgMarks(window) }
  }

  fun topHighYieldChapters(window: WeightageWindow, limit: Int = 8): List<ChapterWeightage> {
    return ALL_CHAPTERS.sortedByDescending { it.avgQuestions(window) }.take(limit)
  }

  private val ABBREV_MAP = mapOf(
    "wave" to listOf("Wave Optics and Optical Instruments", "Oscillations and Waves", "Mechanical Waves"),
    "waves" to listOf("Wave Optics and Optical Instruments", "Oscillations and Waves", "Mechanical Waves"),
    "k.t.g" to listOf("Kinetic Theory"),
    "ktg" to listOf("Kinetic Theory"),
    "calometry" to listOf("Thermodynamics", "Thermal Properties of Matter"),
    "calorimetry" to listOf("Thermodynamics", "Thermal Properties of Matter"),
    "thermodynamics" to listOf("Thermodynamics"),
    "semiconductor" to listOf("Semiconductor Electronics"),
    "optics" to listOf("Ray Optics and Optical Instruments", "Wave Optics and Optical Instruments"),
    "electrochemistry" to listOf("Electrochemistry"),
    "coordination" to listOf("Coordination Compounds"),
    "biomolecules" to listOf("Biomolecules"),
    "inheritance" to listOf("Principles of Inheritance and Variation"),
    "genetics" to listOf("Principles of Inheritance and Variation", "Molecular Basis of Inheritance"),
    "molecular basis" to listOf("Molecular Basis of Inheritance"),
    "biotechnology" to listOf("Biotechnology: Principles and Processes"),
    "living world" to listOf("The Living World"),
    "current electricity" to listOf("Current Electricity"),
    "current" to listOf("Current Electricity"),
    "magnetism" to listOf("Moving Charges and Magnetism", "Magnetism and Matter"),
    "electrostatic" to listOf("Electrostatic Potential and Capacitance", "Electric Charges and Fields"),
    "capacitance" to listOf("Electrostatic Potential and Capacitance"),
    "dual nature" to listOf("Dual Nature of Radiation and Matter"),
    "atoms" to listOf("Atoms"),
    "nuclei" to listOf("Nuclei"),
    "gravitation" to listOf("Gravitation"),
    "work" to listOf("Work, Energy and Power"),
    "motion in a plane" to listOf("Motion in a Plane"),
    "straight line" to listOf("Motion in a Straight Line"),
    "units" to listOf("Units and Measurement"),
    "chemical bonding" to listOf("Chemical Bonding and Molecular Structure"),
    "redox" to listOf("Redox Reactions"),
    "solutions" to listOf("Solutions"),
    "kinetics" to listOf("Chemical Kinetics"),
    "equilibrium" to listOf("Equilibrium"),
    "hydrocarbons" to listOf("Hydrocarbons"),
    "haloalkanes" to listOf("Haloalkanes and Haloarenes"),
    "alcohol" to listOf("Alcohols, Phenols and Ethers"),
    "aldehyde" to listOf("Aldehydes, Ketones and Carboxylic Acids"),
    "amines" to listOf("Amines"),
    "d and f block" to listOf("The d- and f-Block Elements"),
    "p-block" to listOf("The p-Block Elements"),
    "periodic" to listOf("Classification of Elements and Periodicity in Properties"),
    "structure of atom" to listOf("Structure of Atom")
  )

  fun findChaptersInText(rawText: String): List<ChapterWeightage> {
    val lower = rawText.lowercase(Locale.ROOT)
    val matched = LinkedHashSet<ChapterWeightage>()

    // 1. Check abbreviation and acronym mapping
    for ((abbrev, targets) in ABBREV_MAP) {
      if (lower.contains(abbrev)) {
        for (targetName in targets) {
          ALL_CHAPTERS.firstOrNull { it.chapterName.equals(targetName, ignoreCase = true) }?.let {
            matched.add(it)
          }
        }
      }
    }

    // 2. Standard chapter name & keyword matching
    for (ch in ALL_CHAPTERS) {
      val nameLower = ch.chapterName.lowercase(Locale.ROOT)
      val nameWords = nameLower.split(Regex("[^a-z0-9]+")).filter { it.length >= 4 && it !in STOP_WORDS }
      val exactHit = lower.contains(nameLower)
      val strongKeywordHit = ch.keywords.any { kw -> kw.length >= 5 && lower.contains(kw) }
      val wordHitCount = nameWords.count { lower.contains(it) }
      val ratioHit = nameWords.size >= 2 && wordHitCount >= ((nameWords.size * 2) + 2) / 3
      if (exactHit || strongKeywordHit || ratioHit) {
        matched.add(ch)
      }
    }
    return matched.toList()
  }

  private val STOP_WORDS = setOf(
    "some", "basic", "principles", "unit", "life", "plants", "animals", "higher", "human",
    "matter", "motion", "laws", "properties", "elements", "block", "compounds", "reactions",
    "control", "coordination", "variation", "applications", "concepts", "processes", "living",
    "world", "structure", "classification", "organisation", "structural", "chemical", "physical"
  )
}
